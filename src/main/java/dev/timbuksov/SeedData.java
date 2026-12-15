package dev.timbuksov;

import java.math.BigDecimal;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class SeedData {
  @Bean
  CommandLineRunner seed(ProductRepository products) {
    return args -> {
      if (products.count() == 0) {
        products.save(
            new Product("Wireless Mouse", "Ergonomic everyday mouse", new BigDecimal("24.99"), 12));
        products.save(
            new Product(
                "Mechanical Keyboard",
                "Compact keyboard for work and play",
                new BigDecimal("69.00"),
                8));
        products.save(
            new Product("USB-C Hub", "Five port travel hub", new BigDecimal("39.50"), 15));
        products.save(
            new Product("Laptop Stand", "Adjustable aluminum stand", new BigDecimal("34.00"), 10));
      }
    };
  }
}
