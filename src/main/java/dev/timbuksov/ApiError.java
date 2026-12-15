package dev.timbuksov;

import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class ApiError {
  @ExceptionHandler(ResponseStatusException.class)
  public ResponseEntity<Map<String, String>> handle(ResponseStatusException exception) {
    String message = exception.getReason() == null ? "Invalid request" : exception.getReason();
    return ResponseEntity.status(exception.getStatusCode()).body(Map.of("error", message));
  }
}
