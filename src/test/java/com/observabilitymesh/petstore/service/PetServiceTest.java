package com.observabilitymesh.petstore.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

import com.observabilitymesh.petstore.dto.OrderRequest;
import com.observabilitymesh.petstore.dto.PetRequest;
import com.observabilitymesh.petstore.model.Category;
import com.observabilitymesh.petstore.model.Order;
import com.observabilitymesh.petstore.model.OrderStatus;
import com.observabilitymesh.petstore.model.Pet;
import com.observabilitymesh.petstore.model.PetStatus;
import com.observabilitymesh.petstore.model.Tag;
import com.observabilitymesh.petstore.repository.OrderRepository;
import com.observabilitymesh.petstore.repository.PetRepository;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class PetServiceTest {

  @Mock
  private PetRepository petRepository;
  @Mock
  private OrderRepository orderRepository;
  @Mock
  private SequenceService sequenceService;

  @InjectMocks
  private PetService petService;
  @InjectMocks
  private StoreService storeService;

  @Test
  void addUpdateFindDeletePet() {
    when(sequenceService.nextId("pets")).thenReturn(Mono.just(1L));
    when(petRepository.save(any(Pet.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
    when(petRepository.findById(1L)).thenReturn(Mono.just(samplePet(1L, PetStatus.SOLD)));
    when(petRepository.deleteById(1L)).thenReturn(Mono.empty());

    StepVerifier.create(petService.addPet(new PetRequest(
            null, new Category(1L, "Dogs"), "Rex", List.of("url"),
            List.of(new Tag(1L, "Friendly")), PetStatus.AVAILABLE)))
        .assertNext(pet -> {
          assertThat(pet.id()).isEqualTo(1L);
          assertThat(pet.tags().getFirst().name()).isEqualTo("friendly");
        })
        .verifyComplete();

    when(petRepository.findById(1L)).thenReturn(Mono.just(samplePet(1L, PetStatus.AVAILABLE)));
    StepVerifier.create(petService.updatePet(new PetRequest(
            1L, new Category(1L, "Dogs"), "Rex2", List.of("url"), List.of(), PetStatus.SOLD)))
        .assertNext(pet -> assertThat(pet.name()).isEqualTo("Rex2"))
        .verifyComplete();

    StepVerifier.create(petService.findById(1L))
        .assertNext(pet -> assertThat(pet.id()).isEqualTo(1L))
        .verifyComplete();

    StepVerifier.create(petService.deleteById(1L))
        .verifyComplete();

    when(petRepository.findById(1L)).thenReturn(Mono.empty());
    StepVerifier.create(petService.findById(1L))
        .expectErrorSatisfies(ex ->
            assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND))
        .verify();
  }

  @Test
  void updateRequiresIdAndExistingPet() {
    StepVerifier.create(petService.updatePet(new PetRequest(
            null, null, "x", List.of("u"), List.of(), PetStatus.AVAILABLE)))
        .expectErrorSatisfies(ex ->
            assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST))
        .verify();

    when(petRepository.findById(999L)).thenReturn(Mono.empty());
    StepVerifier.create(petService.updatePet(new PetRequest(
            999L, null, "x", List.of("u"), List.of(), PetStatus.AVAILABLE)))
        .expectErrorSatisfies(ex ->
            assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND))
        .verify();
  }

  @Test
  void findByStatusAndTagsValidateInput() {
    StepVerifier.create(petService.findByStatus(List.of()))
        .expectError(ResponseStatusException.class)
        .verify();

    StepVerifier.create(petService.findByStatus(null))
        .expectError(ResponseStatusException.class)
        .verify();

    StepVerifier.create(petService.findByTags(List.of()))
        .expectError(ResponseStatusException.class)
        .verify();

    StepVerifier.create(petService.findByTags(null))
        .expectError(ResponseStatusException.class)
        .verify();

    when(petRepository.findByStatusIn(anyCollection()))
        .thenReturn(Flux.just(samplePet(1L, PetStatus.AVAILABLE)));
    when(petRepository.findByTagNames(anyCollection()))
        .thenReturn(Flux.just(samplePet(1L, PetStatus.AVAILABLE)));

    StepVerifier.create(petService.findByStatus(List.of(PetStatus.AVAILABLE)))
        .expectNextCount(1)
        .verifyComplete();

    StepVerifier.create(petService.findByTags(List.of("Calm")))
        .expectNextCount(1)
        .verifyComplete();
  }

  @Test
  void storeOrderRequiresExistingPet() {
    when(petRepository.findById(42L)).thenReturn(Mono.empty());
    StepVerifier.create(storeService.placeOrder(new OrderRequest(
            null, 42L, 1, null, OrderStatus.PLACED, false)))
        .expectErrorSatisfies(ex ->
            assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND))
        .verify();

    when(petRepository.findById(7L)).thenReturn(Mono.just(samplePet(7L, PetStatus.AVAILABLE)));
    when(sequenceService.nextId("orders")).thenReturn(Mono.just(10L), Mono.just(11L));
    when(orderRepository.save(any(Order.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
    when(petRepository.countByStatus(any(PetStatus.class))).thenReturn(Mono.just(1L));
    when(orderRepository.findById(anyLong())).thenReturn(Mono.just(
        new Order(100L, 7L, 1, Instant.now(), OrderStatus.APPROVED, true)));
    when(orderRepository.deleteById(100L)).thenReturn(Mono.empty());

    Instant shipDate = Instant.parse("2026-07-10T15:00:00Z");
    StepVerifier.create(storeService.placeOrder(new OrderRequest(
            null, 7L, 1, shipDate, OrderStatus.PLACED, false)))
        .assertNext(order -> {
          assertThat(order.id()).isEqualTo(10L);
          assertThat(order.shipDate()).isEqualTo(shipDate);
        })
        .verifyComplete();

    StepVerifier.create(storeService.placeOrder(new OrderRequest(
            null, 7L, 1, null, OrderStatus.PLACED, false)))
        .assertNext(order -> assertThat(order.shipDate()).isNotNull())
        .verifyComplete();

    StepVerifier.create(storeService.getInventory())
        .assertNext(inventory -> assertThat(inventory).containsKeys(PetStatus.values()))
        .verifyComplete();

    StepVerifier.create(storeService.placeOrder(new OrderRequest(
            100L, 7L, 1, null, OrderStatus.APPROVED, true)))
        .assertNext(order -> assertThat(order.id()).isEqualTo(100L))
        .verifyComplete();

    StepVerifier.create(storeService.findOrder(100L))
        .assertNext(order -> assertThat(order.status()).isEqualTo(OrderStatus.APPROVED))
        .verifyComplete();

    StepVerifier.create(storeService.deleteOrder(100L))
        .verifyComplete();

    when(orderRepository.findById(100L)).thenReturn(Mono.empty());
    StepVerifier.create(storeService.findOrder(100L))
        .expectError(ResponseStatusException.class)
        .verify();

    StepVerifier.create(storeService.deleteOrder(100L))
        .expectError(ResponseStatusException.class)
        .verify();
  }

  private static Pet samplePet(Long id, PetStatus status) {
    return new Pet(id, new Category(1L, "Dogs"), "Rex", List.of("url"),
        List.of(new Tag(1L, "friendly")), status);
  }
}
