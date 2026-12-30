package com.equb.payment;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

// The real Feign client with the circuit breaker on. Only equb-service itself is a stand-in.
class EqubServiceCallIntegrationTest extends PaymentIntegrationTestBase {

    private CircuitBreaker breaker() {
        assertThat(circuitBreakers.getAllCircuitBreakers()).hasSize(1);
        return circuitBreakers.getAllCircuitBreakers().iterator().next();
    }

    private void expectUnavailable() {
        ResponseEntity<ProblemDetail> response = submit(ABEBE, 5, "500.00", ProblemDetail.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(response.getBody().getDetail()).isNotBlank();
        assertThat(paymentRepository.count()).isZero();
    }

    @Test
    void theTokenOfEachCallerReachesEqubServiceThroughTheCircuitBreaker() {
        assertThat(submit(ABEBE, 5, "500.00", String.class).getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(submit(SARA, 5, "500.00", String.class).getStatusCode()).isEqualTo(HttpStatus.CREATED);

        assertThat(EQUB_SERVICE.authorizationHeaders()).containsExactly("Bearer " + ABEBE, "Bearer " + SARA);
        // Both calls were counted, so they really went through the circuit breaker.
        assertThat(breaker().getMetrics().getNumberOfSuccessfulCalls()).isEqualTo(2);
    }

    // More than the 10 calls that the circuit breaker looks at. A wrong id is not a sign that the service is down.
    @Test
    void manyMissingEqubsStay404AndDoNotOpenTheCircuitBreaker() {
        for (int i = 0; i < 12; i++) {
            assertThat(submit(ABEBE, 99, "500.00", String.class).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        }

        assertThat(breaker().getState()).isEqualTo(CircuitBreaker.State.CLOSED);
        assertThat(submit(ABEBE, 5, "500.00", String.class).getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void afterTenErrorsTheCircuitBreakerAnswers503WithoutCallingEqubService() {
        EQUB_SERVICE.answerWith(500, "{}");
        for (int i = 0; i < 10; i++) {
            expectUnavailable();
        }
        assertThat(breaker().getState()).isEqualTo(CircuitBreaker.State.OPEN);

        expectUnavailable();
        assertThat(EQUB_SERVICE.authorizationHeaders()).hasSize(10);
    }

    // Longer than the read timeout of these tests, which is 1 second.
    @Test
    void aSlowEqubServiceGives503() {
        EQUB_SERVICE.answerAfter(2000);

        expectUnavailable();
    }
}
