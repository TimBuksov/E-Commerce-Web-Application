package dev.timbuksov;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:checkout-test")
@AutoConfigureMockMvc
class CheckoutTest {
  @Autowired MockMvc mvc;
  @Autowired ObjectMapper mapper;
  @Autowired ProductRepository products;
  @Autowired OrderRepository orders;

  @Test
  void successfulCheckoutStoresOrderAndUpdatesStock() throws Exception {
    Product product =
        products.save(new Product("Test stand", "Fixture", new BigDecimal("7.25"), 3));
    var result =
        checkout(
                """
                [{"productId":%d,"quantity":2}]
                """
                    .formatted(product.id))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.total").value(14.50))
            .andExpect(jsonPath("$.status").value("DEMO_ORDER_CREATED"))
            .andReturn();

    long orderId =
        mapper.readTree(result.getResponse().getContentAsString()).get("orderId").asLong();
    CustomerOrder order = orders.findById(orderId).orElseThrow();
    var line = mapper.readTree(order.itemsJson).get(0);
    assertThat(line.get("productId").asLong()).isEqualTo(product.id);
    assertThat(line.get("quantity").asInt()).isEqualTo(2);
    assertThat(products.findById(product.id).orElseThrow().stock).isEqualTo(1);
  }

  @Test
  void insufficientStockRollsBackEarlierCartLines() throws Exception {
    Product available = products.save(new Product("Available", "Fixture", BigDecimal.ONE, 2));
    Product soldOut = products.save(new Product("Sold out", "Fixture", BigDecimal.ONE, 0));
    long initialOrders = orders.count();

    checkout(
            """
            [{"productId":%d,"quantity":1},{"productId":%d,"quantity":1}]
            """
                .formatted(available.id, soldOut.id))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error").value("Insufficient stock for Sold out"));

    assertThat(products.findById(available.id).orElseThrow().stock).isEqualTo(2);
    assertThat(orders.count()).isEqualTo(initialOrders);
  }

  @Test
  void concurrentOrdersCannotBothPurchaseTheLastUnit() throws Exception {
    Product product = products.save(new Product("Last unit", "Fixture", BigDecimal.ONE, 1));
    long initialOrders = orders.count();
    String line =
        """
        [{"productId":%d,"quantity":1}]
        """
            .formatted(product.id);
    CountDownLatch ready = new CountDownLatch(2);

    try (var executor = Executors.newFixedThreadPool(2)) {
      var first = executor.submit(() -> checkoutTogether(line, ready));
      var second = executor.submit(() -> checkoutTogether(line, ready));

      assertThat(List.of(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS)))
          .containsExactlyInAnyOrder(201, 400);
    }

    assertThat(products.findById(product.id).orElseThrow().stock).isZero();
    assertThat(orders.count()).isEqualTo(initialOrders + 1);
  }

  private int checkoutTogether(String line, CountDownLatch ready) throws Exception {
    ready.countDown();
    assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
    return checkout(line).andReturn().getResponse().getStatus();
  }

  private ResultActions checkout(String items) throws Exception {
    return mvc.perform(
        post("/api/orders")
            .contentType(MediaType.APPLICATION_JSON)
            .content(
                """
                {"customerName":"Demo","email":"demo@example.com","items":%s}
                """
                    .formatted(items)));
  }
}
