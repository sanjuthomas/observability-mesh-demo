package com.observabilitymesh.petstore.model;

import jakarta.validation.constraints.NotBlank;

public record Tag(
    Long id,
    @NotBlank String name
) {
}
