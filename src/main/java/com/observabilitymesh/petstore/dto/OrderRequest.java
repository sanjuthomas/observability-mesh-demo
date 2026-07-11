package com.observabilitymesh.petstore.dto;

import com.observabilitymesh.petstore.model.OrderStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public record OrderRequest(
    Long id,
    @NotNull Long petId,
    @NotNull @Min(1) Integer quantity,
    Instant shipDate,
    @NotNull OrderStatus status,
    boolean complete
) {
}
