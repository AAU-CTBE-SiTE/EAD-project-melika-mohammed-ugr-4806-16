package com.equb.payment;

import static org.assertj.core.api.Assertions.assertThat;

import com.equb.payment.dto.PageResponse;
import com.equb.payment.dto.PaymentResponse;
import com.equb.payment.dto.PaymentSummaryResponse;
import com.equb.payment.entity.PaymentStatus;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CyclicBarrier;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.RequestEntity;

class PaymentIntegrationTest extends PaymentIntegrationTestBase {

    private HttpStatusCode decide(Long id, String action) {
        return post(ADMIN, "/api/payments/" + id + "/" + action, "", String.class).getStatusCode();
    }

    private PageResponse<PaymentResponse> list(String token, String query) {
        return http.exchange(
                RequestEntity.get("/api/payments" + query).headers(h -> h.setBearerAuth(token)).build(),
                new ParameterizedTypeReference<PageResponse<PaymentResponse>>() { }).getBody();
    }

    @Test
    void aRejectedPaymentIsSubmittedAgainInTheSameRowAndConfirmed() {
        PaymentResponse first = submitted(ABEBE);
        assertThat(submit(ABEBE, 5, "500.00", String.class).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        assertThat(decide(first.id(), "reject")).isEqualTo(HttpStatus.OK);
        PaymentResponse second = submitted(ABEBE);

        assertThat(second.id()).isEqualTo(first.id());
        assertThat(second.status()).isEqualTo(PaymentStatus.SUBMITTED);
        assertThat(second.decidedBy()).isNull();
        assertThat(second.decidedAt()).isNull();
        assertThat(decide(first.id(), "confirm")).isEqualTo(HttpStatus.OK);
        assertThat(decide(first.id(), "reject")).isEqualTo(HttpStatus.CONFLICT);
        assertThat(submit(ABEBE, 5, "500.00", String.class).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(paymentRepository.count()).isEqualTo(1);
    }

    // Repeated, because two requests do not overlap in exactly the same way each time.
    @RepeatedTest(10)
    void twoSubmitsAtTheSameMomentSaveOnePayment() {
        CyclicBarrier barrier = new CyclicBarrier(2);
        CompletableFuture<HttpStatusCode> one = together(barrier,
                () -> submit(ABEBE, 5, "500.00", String.class).getStatusCode());
        CompletableFuture<HttpStatusCode> two = together(barrier,
                () -> submit(ABEBE, 5, "500.00", String.class).getStatusCode());

        assertThat(List.of(one.join(), two.join()))
                .containsExactlyInAnyOrder(HttpStatus.CREATED, HttpStatus.CONFLICT);
        assertThat(paymentRepository.count()).isEqualTo(1);
    }

    @RepeatedTest(10)
    void confirmAndRejectAtTheSameMomentLeaveOneDecision() {
        Long id = submitted(ABEBE).id();
        CyclicBarrier barrier = new CyclicBarrier(2);
        CompletableFuture<HttpStatusCode> confirm = together(barrier, () -> decide(id, "confirm"));
        CompletableFuture<HttpStatusCode> reject = together(barrier, () -> decide(id, "reject"));

        assertThat(List.of(confirm.join(), reject.join()))
                .containsExactlyInAnyOrder(HttpStatus.OK, HttpStatus.CONFLICT);
        PaymentStatus winner = confirm.join() == HttpStatus.OK ? PaymentStatus.CONFIRMED : PaymentStatus.REJECTED;
        assertThat(paymentRepository.findById(id).orElseThrow().getStatus()).isEqualTo(winner);
    }

    @Test
    void theAdminSeesAllPaymentsAndAUserOnlyTheirOwn() {
        Long abebe = submitted(ABEBE).id();
        Long sara = submitted(SARA).id();
        decide(sara, "confirm");

        assertThat(list(ADMIN, "").content()).extracting(PaymentResponse::id).containsExactly(abebe, sara);
        assertThat(list(ADMIN, "?equbId=5&status=CONFIRMED").content())
                .extracting(PaymentResponse::id).containsExactly(sara);
        assertThat(list(ADMIN, "?equbId=6").content()).isEmpty();
        assertThat(list(ADMIN, "?page=1&size=1").content()).extracting(PaymentResponse::id).containsExactly(sara);
        assertThat(list(ADMIN, "?size=1").totalElements()).isEqualTo(2);
        assertThat(list(ABEBE, "").content()).extracting(PaymentResponse::id).containsExactly(abebe);
        assertThat(list(ABEBE, "?equbId=5&status=CONFIRMED").content()).isEmpty();
    }

    @Test
    void theSummaryCountsOnlyConfirmedPaymentsOfThatRound() {
        decide(submitted(ABEBE).id(), "confirm");
        submitted(SARA);

        String path = "/internal/payments/summary?equbId=5&round=";
        assertThat(get(ADMIN, path + 1, PaymentSummaryResponse.class).getBody())
                .isEqualTo(new PaymentSummaryResponse(1, List.of(2L), null));
        assertThat(get(SARA, path + 1, PaymentSummaryResponse.class).getBody())
                .isEqualTo(new PaymentSummaryResponse(1, null, PaymentStatus.SUBMITTED));
        assertThat(get(ADMIN, path + 2, PaymentSummaryResponse.class).getBody())
                .isEqualTo(new PaymentSummaryResponse(0, List.of(), null));
    }
}
