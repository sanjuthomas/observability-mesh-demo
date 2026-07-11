package com.observabilitymesh.petstore.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.observabilitymesh.petstore.model.ApiError;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.http.server.RequestPath;
import org.springframework.http.server.reactive.ServerHttpRequest;

class GlobalExceptionHandlerTest {

  private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

  @Test
  void handlesResponseStatusException() {
    ServerWebExchange exchange = exchangeWithPath("/api/v3/pet/1");
    ResponseEntity<ApiError> response = handler.handleResponseStatus(
        new ResponseStatusException(HttpStatus.NOT_FOUND, "Pet not found"), exchange);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().message()).isEqualTo("Pet not found");
    assertThat(response.getBody().path()).isEqualTo("/api/v3/pet/1");
  }

  @Test
  void handlesResponseStatusWithoutReason() {
    ServerWebExchange exchange = exchangeWithPath("/x");
    ResponseEntity<ApiError> response = handler.handleResponseStatus(
        new ResponseStatusException(HttpStatus.CONFLICT), exchange);

    assertThat(response.getBody().message()).isEqualTo("Conflict");
  }

  @Test
  void handlesValidationErrors() {
    BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "petRequest");
    bindingResult.addError(new FieldError("petRequest", "name", "must not be blank"));
    WebExchangeBindException ex = new WebExchangeBindException(null, bindingResult);

    ResponseEntity<ApiError> response = handler.handleValidation(ex, exchangeWithPath("/api/v3/pet"));

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(response.getBody().message()).contains("name: must not be blank");
  }

  @Test
  void handlesIllegalArgument() {
    ResponseEntity<ApiError> response = handler.handleIllegalArgument(
        new IllegalArgumentException("bad arg"), exchangeWithPath("/api"));

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    assertThat(response.getBody().message()).isEqualTo("bad arg");
  }

  @Test
  void apiErrorFactorySetsTimestamp() {
    ApiError error = ApiError.of(500, "Error", "boom", "/");
    assertThat(error.timestamp()).isNotNull();
    assertThat(error.status()).isEqualTo(500);
  }

  private static ServerWebExchange exchangeWithPath(String path) {
    ServerWebExchange exchange = mock(ServerWebExchange.class);
    ServerHttpRequest request = mock(ServerHttpRequest.class);
    when(exchange.getRequest()).thenReturn(request);
    when(request.getPath()).thenReturn(RequestPath.parse(path, null));
    return exchange;
  }
}
