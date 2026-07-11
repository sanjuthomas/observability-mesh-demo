package com.observabilitymesh.petstore.config;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.config.MeterFilter;
import org.springframework.boot.micrometer.metrics.autoconfigure.MeterRegistryCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * HTTP server request metrics tuned for SLO dashboards:
 * common application tags, deny high-cardinality URI tags on actuator/docs,
 * and keep Prometheus scrape focused on request outcome/latency.
 */
@Configuration
public class MetricsConfig {

  @Bean
  MeterRegistryCustomizer<MeterRegistry> metricsCommonTags() {
    return registry -> registry.config()
        .commonTags("application", "petstore-service", "service", "petstore")
        .meterFilter(MeterFilter.deny(id -> {
          String name = id.getName();
          if (!"http.server.requests".equals(name)) {
            return false;
          }
          String uri = id.getTag("uri");
          return uri != null && (uri.startsWith("/actuator")
              || uri.startsWith("/webjars")
              || uri.startsWith("/v3/api-docs")
              || uri.startsWith("/swagger-ui"));
        }));
  }
}
