package com.observabilitymesh.petstore.model;

import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "pets")
public record Pet(
    @Id Long id,
    Category category,
    String name,
    List<String> photoUrls,
    List<Tag> tags,
    PetStatus status
) {
}
