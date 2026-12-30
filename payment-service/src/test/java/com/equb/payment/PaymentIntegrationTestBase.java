package com.equb.payment;

import com.equb.payment.dto.PaymentResponse;
import com.equb.payment.repository.PaymentRepository;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CyclicBarrier;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.RequestEntity;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;

// Starts the whole service with a real PostgreSQL in Docker and the stand-in for equb-service.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
abstract class PaymentIntegrationTestBase {

    static final EqubServiceStub EQUB_SERVICE = new EqubServiceStub();

    static final String ADMIN = TestTokens.create(1, "admin", "ADMIN");
    static final String ABEBE = TestTokens.create(2, "abebe", "USER");
    static final String SARA = TestTokens.create(3, "sara", "USER");

    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    // Started once for all test classes. @Container would restart it on a new port after each class, but Spring
    // keeps the started service and the old port for the next class. Testcontainers removes it at the end.
    static {
        POSTGRES.start();
    }

    @Autowired
    TestRestTemplate http;

    @Autowired
    PaymentRepository paymentRepository;

    @Autowired
    CircuitBreakerRegistry circuitBreakers;

    // Eureka is off, so this list tells the load balancer where "equb-service" is.
    @DynamicPropertySource
    static void equbServiceAddress(DynamicPropertyRegistry registry) {
        registry.add("spring.cloud.discovery.client.simple.instances.equb-service[0].uri", EQUB_SERVICE::url);
    }

    @BeforeEach
    void startClean() {
        // The default client sends a request again after a 503. This one sends each request once.
        http.getRestTemplate().setRequestFactory(new JdkClientHttpRequestFactory());
        EQUB_SERVICE.reset();
        circuitBreakers.getAllCircuitBreakers().forEach(CircuitBreaker::reset);
        paymentRepository.deleteAll();
    }

    <T> ResponseEntity<T> submit(String token, long equbId, String amount, Class<T> type) {
        return post(token, "/api/payments",
                Map.of("equbId", equbId, "amount", amount, "reference", "TX-1"), type);
    }

    PaymentResponse submitted(String token) {
        return submit(token, 5, "500.00", PaymentResponse.class).getBody();
    }

    <T> ResponseEntity<T> post(String token, String path, Object body, Class<T> type) {
        return http.exchange(RequestEntity.post(path).headers(h -> h.setBearerAuth(token)).body(body), type);
    }

    <T> ResponseEntity<T> get(String token, String path, Class<T> type) {
        return http.exchange(RequestEntity.get(path).headers(h -> h.setBearerAuth(token)).build(), type);
    }

    // Both threads wait at the barrier until the other one is there too, and then call together.
    static <T> CompletableFuture<T> together(CyclicBarrier barrier, Supplier<T> call) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                barrier.await();
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
            return call.get();
        });
    }
}
