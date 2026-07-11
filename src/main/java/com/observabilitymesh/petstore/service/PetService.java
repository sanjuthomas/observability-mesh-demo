package com.observabilitymesh.petstore.service;

import com.observabilitymesh.petstore.dto.PetRequest;
import com.observabilitymesh.petstore.model.Pet;
import com.observabilitymesh.petstore.model.PetStatus;
import com.observabilitymesh.petstore.repository.PetRepository;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
public class PetService {

  private final PetRepository petRepository;
  private final SequenceService sequenceService;

  public PetService(PetRepository petRepository, SequenceService sequenceService) {
    this.petRepository = petRepository;
    this.sequenceService = sequenceService;
  }

  public Mono<Pet> addPet(PetRequest request) {
    Mono<Long> idMono = request.id() != null
        ? Mono.just(request.id())
        : sequenceService.nextId("pets");
    return idMono.flatMap(id -> petRepository.save(toPet(request, id)));
  }

  public Mono<Pet> updatePet(PetRequest request) {
    if (request.id() == null) {
      return Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pet id is required for update"));
    }
    return petRepository.findById(request.id())
        .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Pet not found")))
        .flatMap(existing -> petRepository.save(toPet(request, request.id())));
  }

  public Mono<Pet> findById(Long petId) {
    return petRepository.findById(petId)
        .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Pet not found")));
  }

  public Flux<Pet> findByStatus(List<PetStatus> statuses) {
    if (statuses == null || statuses.isEmpty()) {
      return Flux.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "Status is required"));
    }
    return petRepository.findByStatusIn(statuses);
  }

  public Flux<Pet> findByTags(List<String> tags) {
    if (tags == null || tags.isEmpty()) {
      return Flux.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tags are required"));
    }
    List<String> normalized = tags.stream()
        .map(tag -> tag.toLowerCase(Locale.ROOT))
        .toList();
    return petRepository.findByTagNames(normalized);
  }

  public Mono<Void> deleteById(Long petId) {
    return petRepository.findById(petId)
        .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Pet not found")))
        .flatMap(pet -> petRepository.deleteById(petId));
  }

  private static Pet toPet(PetRequest request, Long id) {
    List<com.observabilitymesh.petstore.model.Tag> tags = request.tags() == null
        ? List.of()
        : request.tags().stream()
            .map(tag -> new com.observabilitymesh.petstore.model.Tag(
                tag.id(),
                tag.name() == null ? null : tag.name().toLowerCase(Locale.ROOT)))
            .toList();
    return new Pet(
        id,
        request.category(),
        request.name(),
        request.photoUrls(),
        tags,
        request.status());
  }
}
