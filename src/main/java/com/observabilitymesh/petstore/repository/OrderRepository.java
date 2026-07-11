package com.observabilitymesh.petstore.repository;

import com.observabilitymesh.petstore.model.Order;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;

public interface OrderRepository extends ReactiveMongoRepository<Order, Long> {
}
