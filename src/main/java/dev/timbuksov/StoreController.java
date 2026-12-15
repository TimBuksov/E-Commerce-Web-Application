package dev.timbuksov;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class StoreController {
  private final ProductRepository products;
  private final CheckoutService checkout;

  StoreController(ProductRepository products, CheckoutService checkout) {
    this.products = products;
    this.checkout = checkout;
  }

  @GetMapping("/products")
  public List<Product> list(@RequestParam(required = false) String search) {
    var catalog = products.findAll();
    if (search == null) {
      return catalog;
    }

    String query = search.toLowerCase(Locale.ROOT);
    return catalog.stream()
        .filter(product -> product.name.toLowerCase(Locale.ROOT).contains(query))
        .toList();
  }

  @PostMapping("/orders")
  @ResponseStatus(HttpStatus.CREATED)
  public CheckoutService.OrderResult createOrder(
      @Valid @RequestBody CheckoutService.CheckoutRequest request) {
    return checkout.createOrder(request);
  }
}
