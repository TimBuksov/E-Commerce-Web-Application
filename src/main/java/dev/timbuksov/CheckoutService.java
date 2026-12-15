package dev.timbuksov;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CheckoutService {
  private static final int MAX_CART_LINES = 40;

  private final ProductRepository products;
  private final OrderRepository orders;
  private final ObjectMapper mapper;

  CheckoutService(ProductRepository products, OrderRepository orders, ObjectMapper mapper) {
    this.products = products;
    this.orders = orders;
    this.mapper = mapper;
  }

  record CartLine(@NotNull Long productId, @Min(1) int quantity) {}

  record CheckoutRequest(
      @NotBlank String customerName,
      @Email @NotBlank String email,
      @NotEmpty List<@NotNull @Valid CartLine> items) {}

  record OrderLine(Long productId, String name, int quantity, BigDecimal unitPrice) {}

  record OrderResult(Long orderId, BigDecimal total, String status) {}

  @Transactional
  public OrderResult createOrder(CheckoutRequest request) {
    List<CartLine> items = request.items();
    if (items.size() > MAX_CART_LINES) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cart too large");
    }
    Map<Long, Product> productsById = lockProducts(items);

    BigDecimal total = BigDecimal.ZERO;
    List<OrderLine> lines = new ArrayList<>();
    for (CartLine line : items) {
      Product product = productsById.get(line.productId());
      int quantity = line.quantity();
      if (product.stock < quantity) {
        throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST, "Insufficient stock for " + product.name);
      }
      total = total.add(product.price.multiply(BigDecimal.valueOf(quantity)));
      product.stock -= quantity;
      lines.add(new OrderLine(product.id, product.name, quantity, product.price));
    }

    CustomerOrder order = new CustomerOrder();
    order.customerName = request.customerName();
    order.email = request.email();
    order.total = total;
    try {
      order.itemsJson = mapper.writeValueAsString(lines);
    } catch (JsonProcessingException exception) {
      throw new IllegalStateException("Could not serialize order items", exception);
    }
    CustomerOrder savedOrder = orders.save(order);
    return new OrderResult(savedOrder.id, total, "DEMO_ORDER_CREATED");
  }

  private Map<Long, Product> lockProducts(List<CartLine> items) {
    // Acquire locks in the same order when carts share products.
    List<Long> productIds = items.stream().map(CartLine::productId).distinct().sorted().toList();
    if (productIds.size() != items.size()) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Duplicate product");
    }

    Map<Long, Product> productsById = new HashMap<>();
    for (Long productId : productIds) {
      Product product =
          products
              .findForCheckout(productId)
              .orElseThrow(
                  () -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown product"));
      productsById.put(productId, product);
    }
    return productsById;
  }
}
