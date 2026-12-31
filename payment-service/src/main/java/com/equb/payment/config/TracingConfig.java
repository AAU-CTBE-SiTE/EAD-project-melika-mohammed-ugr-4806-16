package com.equb.payment.config;

import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationPredicate;
import io.micrometer.observation.ObservationView;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.server.observation.ServerRequestObservationContext;

// Keeps Jaeger easy to read. Only a request to the API starts a trace, so health checks, Eureka calls and web
// pages are left out.
@Configuration
public class TracingConfig {

    @Bean
    public ObservationPredicate onlyApiRequests() {
        return (name, context) -> {
            if (context instanceof ServerRequestObservationContext request) {
                String path = request.getCarrier().getRequestURI();
                return path.startsWith("/api/") || path.startsWith("/internal/");
            }
            // Every other step must belong to a request. NOOP is the parent when that request was left out.
            ObservationView parent = context.getParentObservation();
            return parent != null && parent != Observation.NOOP;
        };
    }
}
