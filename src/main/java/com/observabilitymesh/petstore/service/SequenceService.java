package com.observabilitymesh.petstore.service;

import static org.springframework.data.mongodb.core.FindAndModifyOptions.options;
import static org.springframework.data.mongodb.core.query.Criteria.where;
import static org.springframework.data.mongodb.core.query.Query.query;

import com.observabilitymesh.petstore.model.CounterDocument;
import org.springframework.data.mongodb.core.ReactiveMongoTemplate;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Service
public class SequenceService {

  private final ReactiveMongoTemplate mongoTemplate;

  public SequenceService(ReactiveMongoTemplate mongoTemplate) {
    this.mongoTemplate = mongoTemplate;
  }

  public Mono<Long> nextId(String sequenceName) {
    return mongoTemplate.findAndModify(
            query(where("_id").is(sequenceName)),
            new Update().inc("seq", 1),
            options().returnNew(true).upsert(true),
            CounterDocument.class)
        .map(CounterDocument::seq);
  }
}
