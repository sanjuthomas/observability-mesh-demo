package com.observabilitymesh.petstore.config;

import static org.assertj.core.api.Assertions.assertThat;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class MetricsConfigTest {

  @Test
  void appliesCommonTagsAndDeniesNoiseUrisViaRegistry() {
    MetricsConfig config = new MetricsConfig();
    SimpleMeterRegistry registry = new SimpleMeterRegistry();
    config.metricsCommonTags().customize(registry);

    Counter counter = registry.counter("demo.counter");
    counter.increment();
    assertThat(registry.find("demo.counter").tags("application", "petstore-service").counter()).isNotNull();
    assertThat(registry.find("demo.counter").tags("service", "petstore").counter()).isNotNull();

    registry.timer("http.server.requests", "uri", "/api/v3/pet/{petId}", "method", "GET", "status", "200", "outcome", "SUCCESS")
        .record(Duration.ofMillis(5));
    assertThat(registry.find("http.server.requests").tag("uri", "/api/v3/pet/{petId}").timer()).isNotNull();

    registry.timer("http.server.requests", "uri", "/actuator/prometheus", "method", "GET", "status", "200", "outcome", "SUCCESS")
        .record(Duration.ofMillis(1));
    registry.timer("http.server.requests", "uri", "/swagger-ui/index.html", "method", "GET", "status", "200", "outcome", "SUCCESS")
        .record(Duration.ofMillis(1));
    registry.timer("http.server.requests", "uri", "/v3/api-docs", "method", "GET", "status", "200", "outcome", "SUCCESS")
        .record(Duration.ofMillis(1));
    registry.timer("http.server.requests", "uri", "/webjars/swagger-ui/index.css", "method", "GET", "status", "200", "outcome", "SUCCESS")
        .record(Duration.ofMillis(1));
    registry.timer("http.server.requests", "method", "GET", "status", "200", "outcome", "SUCCESS")
        .record(Duration.ofMillis(1));

    assertThat(registry.find("http.server.requests").tag("uri", "/actuator/prometheus").timer()).isNull();
    assertThat(registry.find("http.server.requests").tag("uri", "/swagger-ui/index.html").timer()).isNull();
    assertThat(registry.find("http.server.requests").tag("uri", "/v3/api-docs").timer()).isNull();
    assertThat(registry.find("http.server.requests").tag("uri", "/webjars/swagger-ui/index.css").timer()).isNull();
    assertThat(registry.find("http.server.requests").tag("method", "GET").timers()).isNotEmpty();

    registry.gauge("jvm.memory.used", 1);
    assertThat(registry.find("jvm.memory.used").gauge()).isNotNull();
  }
}
