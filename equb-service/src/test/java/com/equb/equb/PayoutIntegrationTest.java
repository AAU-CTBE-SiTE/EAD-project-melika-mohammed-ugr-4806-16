package com.equb.equb;

import static org.assertj.core.api.Assertions.assertThat;

import com.equb.equb.dto.CreateEqubRequest;
import com.equb.equb.dto.CurrentRoundStatusResponse;
import com.equb.equb.dto.EqubDetailResponse;
import com.equb.equb.dto.EqubResponse;
import com.equb.equb.dto.MemberPaymentResponse;
import com.equb.equb.dto.MemberResponse;
import com.equb.equb.dto.MyEqubResponse;
import com.equb.equb.dto.PageResponse;
import com.equb.equb.dto.RoundResponse;
import com.equb.equb.entity.EqubStatus;
import com.equb.equb.entity.RoundStatus;
import com.equb.equb.service.MemberShuffler;
import feign.RequestInterceptor;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CyclicBarrier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.RequestEntity;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

// The whole service with a real PostgreSQL, the real Feign client and a stand-in for payment-service.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class PayoutIntegrationTest {

    private static final PaymentServiceStub PAYMENT_SERVICE = new PaymentServiceStub();

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    private static final Instant NOW = Instant.parse("2027-01-10T09:00:00Z");

    private static final String ADMIN = TestTokens.create(1, "admin", "ADMIN");
    private static final String ABEBE = TestTokens.create(2, "abebe", "USER");
    private static final String SARA = TestTokens.create(3, "sara", "USER");
    private static final String DAWIT = TestTokens.create(4, "dawit", "USER");

    // One entry for each call to payment-service: was a database transaction open at that moment?
    private static final List<Boolean> TRANSACTION_OPEN = new CopyOnWriteArrayList<>();

    @TestConfiguration
    static class CallRecorder {

        @Bean
        RequestInterceptor transactionRecorder() {
            return template -> TRANSACTION_OPEN.add(TransactionSynchronizationManager.isActualTransactionActive());
        }
    }

    @TestBean
    private Clock clock;

    @TestBean
    private MemberShuffler memberShuffler;

    @Autowired
    private TestRestTemplate http;

    @Autowired
    private CircuitBreakerRegistry circuitBreakers;

    static Clock clock() {
        return Clock.fixed(NOW, ZoneOffset.UTC);
    }

    // The members keep the order in which they joined: abebe, sara, dawit.
    static MemberShuffler memberShuffler() {
        return members -> { };
    }

    // Eureka is off, so this list tells the load balancer where "payment-service" is.
    @DynamicPropertySource
    static void paymentServiceAddress(DynamicPropertyRegistry registry) {
        registry.add("spring.cloud.discovery.client.simple.instances.payment-service[0].uri", PAYMENT_SERVICE::url);
    }

    @BeforeEach
    void startClean() {
        // The default client sends a request again after a 503. This one sends each request once.
        http.getRestTemplate().setRequestFactory(new JdkClientHttpRequestFactory());
        PAYMENT_SERVICE.reset();
        TRANSACTION_OPEN.clear();
        circuitBreakers.getAllCircuitBreakers().forEach(CircuitBreaker::reset);
    }

    private <T> ResponseEntity<T> post(String token, String path, Object body, Class<T> type) {
        return http.exchange(RequestEntity.post(path).headers(h -> h.setBearerAuth(token)).body(body), type);
    }

    private <T> ResponseEntity<T> get(String token, String path, Class<T> type) {
        return http.exchange(RequestEntity.get(path).headers(h -> h.setBearerAuth(token)).build(), type);
    }

    private <T> ResponseEntity<T> payOut(Long equbId, Class<T> type) {
        return post(ADMIN, "/api/equbs/" + equbId + "/rounds/current/payout", "", type);
    }

    private RoundResponse[] rounds(Long equbId) {
        return get(ADMIN, "/api/equbs/" + equbId + "/rounds", RoundResponse[].class).getBody();
    }

    // Reads the numbers from the list, from the detail and from "mine". All three must agree.
    private void expectCounts(Long equbId, String member, int memberCount, int paidRounds) {
        EqubResponse detail = get(ADMIN, "/api/equbs/" + equbId, EqubDetailResponse.class).getBody().equb();
        assertThat(detail.memberCount()).isEqualTo(memberCount);
        assertThat(detail.paidRounds()).isEqualTo(paidRounds);
        PageResponse<EqubResponse> list = http.exchange(
                RequestEntity.get("/api/equbs?size=100").headers(h -> h.setBearerAuth(ADMIN)).build(),
                new ParameterizedTypeReference<PageResponse<EqubResponse>>() { }).getBody();
        assertThat(list.content()).contains(detail);
        assertThat(get(member, "/api/equbs/mine", MyEqubResponse[].class).getBody())
                .extracting(MyEqubResponse::equb).contains(detail);
    }

    private EqubStatus equbStatus(Long equbId) {
        return get(ADMIN, "/api/equbs/" + equbId, EqubDetailResponse.class).getBody().equb().status();
    }

    private Long openEqub(String... members) {
        Long id = post(ADMIN, "/api/equbs", new CreateEqubRequest("Family", new BigDecimal("500.00"), 3, 30),
                EqubResponse.class).getBody().id();
        post(ADMIN, "/api/equbs/" + id + "/open", "", String.class);
        for (String member : members) {
            assertThat(post(member, "/api/equbs/" + id + "/join", "", String.class).getStatusCode())
                    .isEqualTo(HttpStatus.CREATED);
        }
        return id;
    }

    private Long startedEqub(String... members) {
        Long id = openEqub(members);
        assertThat(post(ADMIN, "/api/equbs/" + id + "/start", "", String.class).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        return id;
    }

    private void expectNothingPaid(Long equbId) {
        assertThat(rounds(equbId)).singleElement().satisfies(round -> {
            assertThat(round.status()).isEqualTo(RoundStatus.COLLECTING);
            assertThat(round.paidOutAt()).isNull();
        });
        assertThat(equbStatus(equbId)).isEqualTo(EqubStatus.ACTIVE);
    }

    @Test
    void everyMemberReceivesOnceAndTheLastPayoutCompletesTheEqub() {
        Long id = startedEqub(ABEBE, SARA, DAWIT);
        for (int roundNo = 1; roundNo <= 3; roundNo++) {
            assertThat(equbStatus(id)).isEqualTo(EqubStatus.ACTIVE);
            PAYMENT_SERVICE.confirm(id, roundNo, 2L, 3L, 4L);

            ResponseEntity<RoundResponse> response = payOut(id, RoundResponse.class);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(response.getBody().roundNo()).isEqualTo(roundNo);
            assertThat(response.getBody().status()).isEqualTo(RoundStatus.PAID_OUT);
            expectCounts(id, ABEBE, 3, roundNo);
        }

        assertThat(equbStatus(id)).isEqualTo(EqubStatus.COMPLETED);
        assertThat(rounds(id)).containsExactly(
                new RoundResponse(1, new MemberResponse(2L, "abebe"), RoundStatus.PAID_OUT,
                        LocalDate.of(2027, 2, 9), NOW),
                new RoundResponse(2, new MemberResponse(3L, "sara"), RoundStatus.PAID_OUT,
                        LocalDate.of(2027, 3, 11), NOW),
                new RoundResponse(3, new MemberResponse(4L, "dawit"), RoundStatus.PAID_OUT,
                        LocalDate.of(2027, 4, 10), NOW));

        // A completed equb pays nobody again.
        assertThat(payOut(id, String.class).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(rounds(id)).hasSize(3);
    }

    @Test
    void payoutSendsTheTokenAndCallsPaymentServiceOutsideTheTransaction() {
        Long id = startedEqub(ABEBE, SARA);
        PAYMENT_SERVICE.confirm(id, 1, 2L, 3L);

        assertThat(payOut(id, String.class).getStatusCode()).isEqualTo(HttpStatus.OK);

        assertThat(PAYMENT_SERVICE.authorizationHeaders()).containsExactly("Bearer " + ADMIN);
        assertThat(TRANSACTION_OPEN).containsExactly(false);
        // The call was counted, so it really went through the circuit breaker.
        assertThat(circuitBreakers.getAllCircuitBreakers()).singleElement().satisfies(breaker ->
                assertThat(breaker.getMetrics().getNumberOfSuccessfulCalls()).isEqualTo(1));
    }

    // User 99 is not a member. Only the count would be right, so the ids must be compared.
    @Test
    void oneMissingPaymentGives409AndPaysNothing() {
        Long id = startedEqub(ABEBE, SARA, DAWIT);
        PAYMENT_SERVICE.confirm(id, 1, 2L, 3L, 99L);

        ResponseEntity<ProblemDetail> response = payOut(id, ProblemDetail.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().getDetail()).contains("1 of 3");
        expectNothingPaid(id);
    }

    @Test
    void aStoppedPaymentServiceGives503AndPaysNothing() {
        Long id = startedEqub(ABEBE, SARA);
        PAYMENT_SERVICE.confirm(id, 1, 2L, 3L);
        PAYMENT_SERVICE.stop();
        try {
            ResponseEntity<ProblemDetail> response = payOut(id, ProblemDetail.class);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
            assertThat(response.getBody().getDetail())
                    .isEqualTo("payment-service is not available now. Try again later");
            expectNothingPaid(id);
        } finally {
            PAYMENT_SERVICE.start();
        }

        assertThat(payOut(id, String.class).getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void anErrorInPaymentServiceGives503AndPaysNothing() {
        Long id = startedEqub(ABEBE, SARA);
        PAYMENT_SERVICE.confirm(id, 1, 2L, 3L);
        PAYMENT_SERVICE.answerWithStatus(500);

        assertThat(payOut(id, String.class).getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        expectNothingPaid(id);
    }

    // The slow answer keeps both requests waiting together, so both have already passed the first check.
    @RepeatedTest(10)
    void twoPayoutsAtTheSameMomentPayOnlyOnce() {
        Long id = startedEqub(ABEBE, SARA, DAWIT);
        PAYMENT_SERVICE.confirm(id, 1, 2L, 3L, 4L);
        PAYMENT_SERVICE.answerAfter(200);
        CyclicBarrier barrier = new CyclicBarrier(2);

        CompletableFuture<HttpStatusCode> one = payOutTogether(barrier, id);
        CompletableFuture<HttpStatusCode> two = payOutTogether(barrier, id);

        assertThat(List.of(one.join(), two.join())).containsExactlyInAnyOrder(HttpStatus.OK, HttpStatus.CONFLICT);
        assertThat(PAYMENT_SERVICE.authorizationHeaders()).hasSize(2);
        assertThat(rounds(id)).extracting(RoundResponse::status)
                .containsExactly(RoundStatus.PAID_OUT, RoundStatus.COLLECTING);
    }

    private CompletableFuture<HttpStatusCode> payOutTogether(CyclicBarrier barrier, Long equbId) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                barrier.await();
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
            return payOut(equbId, String.class).getStatusCode();
        });
    }

    @Test
    void theAdminSeesEachMemberAndAMemberOnlyTheirOwnStatus() {
        Long id = startedEqub(ABEBE, SARA);
        PAYMENT_SERVICE.confirm(id, 1, 2L);
        String path = "/api/equbs/" + id + "/rounds/current/status";

        assertThat(get(ADMIN, path, CurrentRoundStatusResponse.class).getBody()).isEqualTo(
                new CurrentRoundStatusResponse(1, RoundStatus.COLLECTING, 1, 2, null, List.of(
                        new MemberPaymentResponse(2L, "abebe", true), new MemberPaymentResponse(3L, "sara", false))));
        assertThat(get(ABEBE, path, CurrentRoundStatusResponse.class).getBody()).isEqualTo(
                new CurrentRoundStatusResponse(1, RoundStatus.COLLECTING, 1, 2, "CONFIRMED", null));
        assertThat(get(SARA, path, CurrentRoundStatusResponse.class).getBody()).isEqualTo(
                new CurrentRoundStatusResponse(1, RoundStatus.COLLECTING, 1, 2, "NOT_SUBMITTED", null));
        assertThat(get(DAWIT, path, String.class).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }
}
