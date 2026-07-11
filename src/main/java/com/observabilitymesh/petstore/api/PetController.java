package com.observabilitymesh.petstore.api;

import com.observabilitymesh.petstore.dto.PetRequest;
import com.observabilitymesh.petstore.model.Pet;
import com.observabilitymesh.petstore.model.PetStatus;
import com.observabilitymesh.petstore.service.PetService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/v3/pet")
public class PetController {

  private final PetService petService;

  public PetController(PetService petService) {
    this.petService = petService;
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public Mono<Pet> addPet(@Valid @RequestBody PetRequest request) {
    return petService.addPet(request);
  }

  @PutMapping
  public Mono<Pet> updatePet(@Valid @RequestBody PetRequest request) {
    return petService.updatePet(request);
  }

  @GetMapping("/{petId}")
  public Mono<Pet> getPet(@PathVariable Long petId) {
    return petService.findById(petId);
  }

  @GetMapping("/findByStatus")
  public Flux<Pet> findByStatus(@RequestParam List<PetStatus> status) {
    return petService.findByStatus(status);
  }

  @GetMapping("/findByTags")
  public Flux<Pet> findByTags(@RequestParam List<String> tags) {
    return petService.findByTags(tags);
  }

  @DeleteMapping("/{petId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public Mono<Void> deletePet(@PathVariable Long petId) {
    return petService.deleteById(petId);
  }
}
