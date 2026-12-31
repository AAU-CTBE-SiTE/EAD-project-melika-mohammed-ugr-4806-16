package com.equb.equb.config;

import static org.assertj.core.api.Assertions.assertThat;

import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationPredicate;
import io.micrometer.observation.ObservationRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.server.observation.ServerRequestObservationContext;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class TracingConfigTest {

    private final ObservationPredicate predicate = new TracingConfig().onlyApiRequests();

    @ParameterizedTest
    @CsvSource({"/api/equbs/1, true", "/internal/equbs/1/current-round, true", "/actuator/health, false",
            "/v3/api-docs, false"})
    void onlyApiRequestsAreTraced(String path, boolean traced) {
        assertThat(predicate.test("http.server.requests", new ServerRequestObservationContext(
                new MockHttpServletRequest("GET", path), new MockHttpServletResponse()))).isEqualTo(traced);
    }

    @Test
    void aStepIsTracedOnlyInsideATracedRequest() {
        Observation.Context step = new Observation.Context();
        assertThat(predicate.test("jdbc.query", step)).isFalse();

        step.setParentObservation(Observation.NOOP);
        assertThat(predicate.test("jdbc.query", step)).isFalse();

        ObservationRegistry registry = ObservationRegistry.create();
        registry.observationConfig().observationHandler(context -> true);
        step.setParentObservation(Observation.createNotStarted("request", registry));
        assertThat(predicate.test("jdbc.query", step)).isTrue();
    }
}
