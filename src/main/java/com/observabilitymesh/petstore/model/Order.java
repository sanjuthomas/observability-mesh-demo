package com.observabilitymesh.petstore.model;

import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "orders")
public record Order(
    @Id Long id,
    Long petId,
    Integer quantity,
    Instant shipDate,
    OrderStatus status,
    boolean complete
) {
}
