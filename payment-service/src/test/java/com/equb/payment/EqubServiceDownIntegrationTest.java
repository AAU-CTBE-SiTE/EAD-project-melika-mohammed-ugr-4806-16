package com.equb.payment;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.TestPropertySource;

// Nothing listens on port 1, so each connection is refused, the same as when equb-service is stopped.
@TestPropertySource(properties = "spring.cloud.openfeign.client.config.equb-service.url=http://127.0.0.1:1")
class EqubServiceDownIntegrationTest extends PaymentIntegrationTestBase {

    @Test
    void submitGives503AndSavesNothing() {
        ResponseEntity<ProblemDetail> response = submit(ABEBE, 5, "500.00", ProblemDetail.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(response.getBody().getDetail()).isEqualTo("equb-service is not available now. Try again later");
        assertThat(EQUB_SERVICE.authorizationHeaders()).isEmpty();
        assertThat(paymentRepository.count()).isZero();
    }
}
