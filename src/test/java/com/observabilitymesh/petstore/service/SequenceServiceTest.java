package com.observabilitymesh.petstore.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.observabilitymesh.petstore.model.CounterDocument;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mongodb.MongoDBContainer;
import reactor.test.StepVerifier;

@SpringBootTest
@Testcontainers
@ActiveProfiles("test")
class SequenceServiceTest {

  @Container
  @ServiceConnection
  static MongoDBContainer mongo = new MongoDBContainer("mongo:7.0");

  @Autowired
  private SequenceService sequenceService;

  @Test
  void incrementsSequence() {
    StepVerifier.create(sequenceService.nextId("pets")
            .flatMap(first -> sequenceService.nextId("pets").map(second -> first + ":" + second)))
        .assertNext(value -> {
          String[] parts = value.split(":");
          assertThat(Long.parseLong(parts[1])).isEqualTo(Long.parseLong(parts[0]) + 1);
        })
        .verifyComplete();
  }

  @Test
  void counterDocumentExposesFields() {
    CounterDocument counter = new CounterDocument("pets", 3L);
    assertThat(counter.id()).isEqualTo("pets");
    assertThat(counter.seq()).isEqualTo(3L);
  }
}
