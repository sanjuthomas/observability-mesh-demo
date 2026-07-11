package com.observabilitymesh.petstore.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "counters")
public record CounterDocument(
    @Id String id,
    long seq
) {
}
