package com.equb.equb;

import static org.assertj.core.api.Assertions.assertThat;

import com.equb.equb.dto.CreateEqubRequest;
import com.equb.equb.dto.EqubDetailResponse;
import com.equb.equb.dto.EqubResponse;
import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CyclicBarrier;
import org.junit.jupiter.api.RepeatedTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.RequestEntity;
import org.springframework.http.ResponseEntity;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

// Starts the whole service with a real PostgreSQL in Docker, and calls it over HTTP.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class JoinLastPlaceIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    private static final String ADMIN = TestTokens.create(1, "admin", "ADMIN");
    private static final String ABEBE = TestTokens.create(2, "abebe", "USER");
    private static final String SARA = TestTokens.create(3, "sara", "USER");
    private static final String DAWIT = TestTokens.create(4, "dawit", "USER");

    @Autowired
    private TestRestTemplate http;

    private <T> ResponseEntity<T> post(String token, String path, Object body, Class<T> type) {
        return http.exchange(
                RequestEntity.post(path).headers(h -> h.setBearerAuth(token)).body(body == null ? "" : body), type);
    }

    private HttpStatusCode join(String token, Long equbId) {
        return post(token, "/api/equbs/" + equbId + "/join", null, String.class).getStatusCode();
    }

    // Both threads wait at the barrier until the other one is there too, and then join together.
    private CompletableFuture<HttpStatusCode> joinTogether(CyclicBarrier barrier, String token, Long equbId) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                barrier.await();
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
            return join(token, equbId);
        });
    }

    // Repeated, because two requests do not overlap in exactly the same way each time.
    @RepeatedTest(10)
    void onlyOneOfTwoUsersGetsTheLastPlace() {
        Long equbId = post(ADMIN, "/api/equbs",
                new CreateEqubRequest("Family", new BigDecimal("500.00"), 2, 30), EqubResponse.class).getBody().id();
        assertThat(post(ADMIN, "/api/equbs/" + equbId + "/open", null, String.class).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        assertThat(join(ABEBE, equbId)).isEqualTo(HttpStatus.CREATED);

        CyclicBarrier barrier = new CyclicBarrier(2);
        CompletableFuture<HttpStatusCode> sara = joinTogether(barrier, SARA, equbId);
        CompletableFuture<HttpStatusCode> dawit = joinTogether(barrier, DAWIT, equbId);

        assertThat(List.of(sara.join(), dawit.join()))
                .containsExactlyInAnyOrder(HttpStatus.CREATED, HttpStatus.CONFLICT);
        EqubDetailResponse equb = http.exchange(
                RequestEntity.get("/api/equbs/" + equbId).headers(h -> h.setBearerAuth(ADMIN)).build(),
                EqubDetailResponse.class).getBody();
        assertThat(equb.members()).hasSize(2);
    }
}
