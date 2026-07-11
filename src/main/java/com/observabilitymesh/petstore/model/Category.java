package com.observabilitymesh.petstore.model;

import jakarta.validation.constraints.NotBlank;

public record Category(
    Long id,
    @NotBlank String name
) {
}
