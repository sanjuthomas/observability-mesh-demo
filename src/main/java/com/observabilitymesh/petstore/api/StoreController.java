package com.observabilitymesh.petstore.api;

import com.observabilitymesh.petstore.dto.OrderRequest;
import com.observabilitymesh.petstore.model.Order;
import com.observabilitymesh.petstore.model.PetStatus;
import com.observabilitymesh.petstore.service.StoreService;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/v3/store")
public class StoreController {

  private final StoreService storeService;

  public StoreController(StoreService storeService) {
    this.storeService = storeService;
  }

  @GetMapping("/inventory")
  public Mono<Map<PetStatus, Long>> getInventory() {
    return storeService.getInventory();
  }

  @PostMapping("/order")
  @ResponseStatus(HttpStatus.CREATED)
  public Mono<Order> placeOrder(@Valid @RequestBody OrderRequest request) {
    return storeService.placeOrder(request);
  }

  @GetMapping("/order/{orderId}")
  public Mono<Order> getOrder(@PathVariable Long orderId) {
    return storeService.findOrder(orderId);
  }

  @DeleteMapping("/order/{orderId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public Mono<Void> deleteOrder(@PathVariable Long orderId) {
    return storeService.deleteOrder(orderId);
  }
}
