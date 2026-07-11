package com.observabilitymesh.petstore.repository;

import com.observabilitymesh.petstore.model.Pet;
import com.observabilitymesh.petstore.model.PetStatus;
import java.util.Collection;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface PetRepository extends ReactiveMongoRepository<Pet, Long> {

  Flux<Pet> findByStatusIn(Collection<PetStatus> statuses);

  @Query("{ 'tags.name': { $in: ?0 } }")
  Flux<Pet> findByTagNames(Collection<String> tagNames);

  Mono<Long> countByStatus(PetStatus status);
}
