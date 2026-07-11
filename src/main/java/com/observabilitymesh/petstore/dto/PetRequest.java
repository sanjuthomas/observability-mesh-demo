package com.observabilitymesh.petstore.dto;

import com.observabilitymesh.petstore.model.Category;
import com.observabilitymesh.petstore.model.PetStatus;
import com.observabilitymesh.petstore.model.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record PetRequest(
    Long id,
    @Valid Category category,
    @NotBlank String name,
    @NotEmpty List<@NotBlank String> photoUrls,
    List<@Valid Tag> tags,
    @NotNull PetStatus status
) {
}
