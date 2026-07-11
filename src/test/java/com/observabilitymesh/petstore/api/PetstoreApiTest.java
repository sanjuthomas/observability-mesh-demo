package com.observabilitymesh.petstore.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.observabilitymesh.petstore.dto.OrderRequest;
import com.observabilitymesh.petstore.dto.PetRequest;
import com.observabilitymesh.petstore.model.Category;
import com.observabilitymesh.petstore.model.OrderStatus;
import com.observabilitymesh.petstore.model.Pet;
import com.observabilitymesh.petstore.model.PetStatus;
import com.observabilitymesh.petstore.model.Tag;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mongodb.MongoDBContainer;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
@Testcontainers
@ActiveProfiles("test")
class PetstoreApiTest {

  @Container
  @ServiceConnection
  static MongoDBContainer mongo = new MongoDBContainer("mongo:7.0");

  @Autowired
  private WebTestClient webTestClient;

  @Test
  void petCrudAndQueries() {
    Pet created = webTestClient.post()
        .uri("/api/v3/pet")
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(new PetRequest(
            null,
            new Category(10L, "Birds"),
            "Kiwi",
            List.of("https://example.com/kiwi.jpg"),
            List.of(new Tag(10L, "talkative")),
            PetStatus.AVAILABLE))
        .exchange()
        .expectStatus().isCreated()
        .expectBody(Pet.class)
        .returnResult()
        .getResponseBody();

    assertThat(created).isNotNull();
    assertThat(created.id()).isNotNull();
    assertThat(created.name()).isEqualTo("Kiwi");

    webTestClient.get()
        .uri("/api/v3/pet/{id}", created.id())
        .exchange()
        .expectStatus().isOk()
        .expectBody()
        .jsonPath("$.name").isEqualTo("Kiwi");

    webTestClient.put()
        .uri("/api/v3/pet")
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(new PetRequest(
            created.id(),
            new Category(10L, "Birds"),
            "Kiwi Updated",
            List.of("https://example.com/kiwi.jpg"),
            List.of(new Tag(10L, "talkative")),
            PetStatus.PENDING))
        .exchange()
        .expectStatus().isOk()
        .expectBody()
        .jsonPath("$.name").isEqualTo("Kiwi Updated")
        .jsonPath("$.status").isEqualTo("PENDING");

    webTestClient.get()
        .uri(uriBuilder -> uriBuilder.path("/api/v3/pet/findByStatus")
            .queryParam("status", "PENDING")
            .build())
        .exchange()
        .expectStatus().isOk()
        .expectBodyList(Pet.class)
        .value(pets -> assertThat(pets).anyMatch(p -> p.id().equals(created.id())));

    webTestClient.get()
        .uri(uriBuilder -> uriBuilder.path("/api/v3/pet/findByTags")
            .queryParam("tags", "talkative")
            .build())
        .exchange()
        .expectStatus().isOk()
        .expectBodyList(Pet.class)
        .value(pets -> assertThat(pets).anyMatch(p -> p.id().equals(created.id())));

    webTestClient.delete()
        .uri("/api/v3/pet/{id}", created.id())
        .exchange()
        .expectStatus().isNoContent();

    webTestClient.get()
        .uri("/api/v3/pet/{id}", created.id())
        .exchange()
        .expectStatus().isNotFound()
        .expectBody()
        .jsonPath("$.status").isEqualTo(404)
        .jsonPath("$.message").isEqualTo("Pet not found");
  }

  @Test
  void storeOrderLifecycleAndInventory() {
    Pet pet = webTestClient.post()
        .uri("/api/v3/pet")
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(new PetRequest(
            null,
            new Category(1L, "Dogs"),
            "OrderDog",
            List.of("https://example.com/order-dog.jpg"),
            List.of(),
            PetStatus.AVAILABLE))
        .exchange()
        .expectStatus().isCreated()
        .expectBody(Pet.class)
        .returnResult()
        .getResponseBody();

    assertThat(pet).isNotNull();

    byte[] created = webTestClient.post()
        .uri("/api/v3/store/order")
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(new OrderRequest(
            null,
            pet.id(),
            2,
            Instant.parse("2026-07-10T12:00:00Z"),
            OrderStatus.PLACED,
            false))
        .exchange()
        .expectStatus().isCreated()
        .expectBody()
        .jsonPath("$.petId").isEqualTo(pet.id())
        .jsonPath("$.quantity").isEqualTo(2)
        .jsonPath("$.status").isEqualTo("PLACED")
        .jsonPath("$.id").exists()
        .returnResult()
        .getResponseBodyContent();

    Long orderId = extractOrderId(created);

    webTestClient.get()
        .uri("/api/v3/store/order/{id}", orderId)
        .exchange()
        .expectStatus().isOk()
        .expectBody()
        .jsonPath("$.id").isEqualTo(orderId);

    webTestClient.get()
        .uri("/api/v3/store/inventory")
        .exchange()
        .expectStatus().isOk()
        .expectBody(Map.class)
        .value(inventory -> assertThat(inventory).containsKeys("AVAILABLE", "PENDING", "SOLD"));

    webTestClient.delete()
        .uri("/api/v3/store/order/{id}", orderId)
        .exchange()
        .expectStatus().isNoContent();

    webTestClient.get()
        .uri("/api/v3/store/order/{id}", orderId)
        .exchange()
        .expectStatus().isNotFound();
  }

  @Test
  void validationErrorsReturnApiError() {
    webTestClient.post()
        .uri("/api/v3/pet")
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue("""
            {"name":"","photoUrls":[],"status":"AVAILABLE"}
            """)
        .exchange()
        .expectStatus().isBadRequest()
        .expectBody()
        .jsonPath("$.status").isEqualTo(400)
        .jsonPath("$.error").isEqualTo("Bad Request");
  }

  @Test
  void prometheusExposesHttpServerRequestMetrics() {
    webTestClient.get()
        .uri("/api/v3/pet/findByStatus?status=AVAILABLE")
        .exchange()
        .expectStatus().isOk();

    webTestClient.get()
        .uri("/actuator/prometheus")
        .exchange()
        .expectStatus().isOk()
        .expectBody(String.class)
        .value(body -> {
          assertThat(body).contains("http_server_requests_seconds");
          assertThat(body).contains("application=\"petstore-service\"");
        });
  }

  private static Long extractOrderId(byte[] body) {
    String json = new String(body);
    int idIdx = json.indexOf("\"id\":");
    int start = idIdx + 5;
    while (start < json.length() && !Character.isDigit(json.charAt(start))) {
      start++;
    }
    int end = start;
    while (end < json.length() && Character.isDigit(json.charAt(end))) {
      end++;
    }
    return Long.parseLong(json.substring(start, end));
  }
}
