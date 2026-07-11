package com.observabilitymesh.petstore.service;

import com.observabilitymesh.petstore.dto.OrderRequest;
import com.observabilitymesh.petstore.model.Order;
import com.observabilitymesh.petstore.model.PetStatus;
import com.observabilitymesh.petstore.repository.OrderRepository;
import com.observabilitymesh.petstore.repository.PetRepository;
import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
public class StoreService {

  private final OrderRepository orderRepository;
  private final PetRepository petRepository;
  private final SequenceService sequenceService;

  public StoreService(
      OrderRepository orderRepository,
      PetRepository petRepository,
      SequenceService sequenceService) {
    this.orderRepository = orderRepository;
    this.petRepository = petRepository;
    this.sequenceService = sequenceService;
  }

  public Mono<Map<PetStatus, Long>> getInventory() {
    return Flux.fromArray(PetStatus.values())
        .flatMap(status -> petRepository.countByStatus(status)
            .defaultIfEmpty(0L)
            .map(count -> Map.entry(status, count)))
        .collectMap(Map.Entry::getKey, Map.Entry::getValue, () -> new EnumMap<>(PetStatus.class));
  }

  public Mono<Order> placeOrder(OrderRequest request) {
    return petRepository.findById(request.petId())
        .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Pet not found")))
        .flatMap(pet -> {
          Mono<Long> idMono = request.id() != null
              ? Mono.just(request.id())
              : sequenceService.nextId("orders");
          return idMono.flatMap(id -> orderRepository.save(new Order(
              id,
              request.petId(),
              request.quantity(),
              request.shipDate() == null ? Instant.now() : request.shipDate(),
              request.status(),
              request.complete())));
        });
  }

  public Mono<Order> findOrder(Long orderId) {
    return orderRepository.findById(orderId)
        .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found")));
  }

  public Mono<Void> deleteOrder(Long orderId) {
    return orderRepository.findById(orderId)
        .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found")))
        .flatMap(order -> orderRepository.deleteById(orderId));
  }
}
