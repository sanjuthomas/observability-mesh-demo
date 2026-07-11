package com.observabilitymesh.petstore.config;

import com.observabilitymesh.petstore.model.Category;
import com.observabilitymesh.petstore.model.Pet;
import com.observabilitymesh.petstore.model.PetStatus;
import com.observabilitymesh.petstore.model.Tag;
import com.observabilitymesh.petstore.repository.PetRepository;
import com.observabilitymesh.petstore.service.SequenceService;
import java.util.List;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import reactor.core.publisher.Flux;

@Configuration
@Profile("!test")
public class DemoDataConfig {

  @Bean
  ApplicationRunner seedPets(PetRepository petRepository, SequenceService sequenceService) {
    return args -> petRepository.count()
        .filter(count -> count == 0)
        .flatMapMany(ignored -> Flux.just(
            new PetSeed(new Category(1L, "Dogs"), "Rex",
                List.of("https://example.com/rex.jpg"), List.of(new Tag(1L, "friendly")), PetStatus.AVAILABLE),
            new PetSeed(new Category(1L, "Dogs"), "Bella",
                List.of("https://example.com/bella.jpg"), List.of(new Tag(2L, "trained")), PetStatus.PENDING),
            new PetSeed(new Category(2L, "Cats"), "Luna",
                List.of("https://example.com/luna.jpg"), List.of(new Tag(3L, "calm")), PetStatus.AVAILABLE),
            new PetSeed(new Category(2L, "Cats"), "Milo",
                List.of("https://example.com/milo.jpg"), List.of(new Tag(1L, "friendly")), PetStatus.SOLD)))
        .concatMap(seed -> sequenceService.nextId("pets")
            .flatMap(id -> petRepository.save(new Pet(
                id, seed.category(), seed.name(), seed.photoUrls(), seed.tags(), seed.status()))))
        .then()
        .block();
  }

  private record PetSeed(
      Category category,
      String name,
      List<String> photoUrls,
      List<Tag> tags,
      PetStatus status
  ) {
  }
}
