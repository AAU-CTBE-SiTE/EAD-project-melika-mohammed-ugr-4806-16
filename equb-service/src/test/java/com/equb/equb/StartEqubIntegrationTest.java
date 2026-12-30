package com.equb.equb;

import static org.assertj.core.api.Assertions.assertThat;

import com.equb.equb.dto.CreateEqubRequest;
import com.equb.equb.dto.CurrentRoundResponse;
import com.equb.equb.dto.EqubResponse;
import com.equb.equb.dto.MemberResponse;
import com.equb.equb.dto.MyEqubResponse;
import com.equb.equb.dto.RoundResponse;
import com.equb.equb.entity.EqubStatus;
import com.equb.equb.entity.RoundStatus;
import com.equb.equb.service.MemberShuffler;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Collections;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpStatus;
import org.springframework.http.RequestEntity;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

// Starts the whole service with a real PostgreSQL in Docker, and calls it over HTTP.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class StartEqubIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    private static final String ADMIN = TestTokens.create(1, "admin", "ADMIN");
    private static final String ABEBE = TestTokens.create(2, "abebe", "USER");
    private static final String SARA = TestTokens.create(3, "sara", "USER");
    private static final String DAWIT = TestTokens.create(4, "dawit", "USER");

    // @TestBean replaces the real bean with the result of the static method that has the same name.
    @TestBean
    private Clock clock;

    @TestBean
    private MemberShuffler memberShuffler;

    @Autowired
    private TestRestTemplate http;

    static Clock clock() {
        return Clock.fixed(Instant.parse("2027-01-10T09:00:00Z"), ZoneOffset.UTC);
    }

    // The last member who joined receives the pot first.
    static MemberShuffler memberShuffler() {
        return Collections::reverse;
    }

    private <T> ResponseEntity<T> post(String token, String path, Object body, Class<T> type) {
        return http.exchange(RequestEntity.post(path).headers(h -> h.setBearerAuth(token)).body(body), type);
    }

    private <T> T get(String token, String path, Class<T> type) {
        return http.exchange(RequestEntity.get(path).headers(h -> h.setBearerAuth(token)).build(), type).getBody();
    }

    @Test
    void createOpenJoinAndStart() {
        Long id = post(ADMIN, "/api/equbs", new CreateEqubRequest("Family", new BigDecimal("500.00"), 3, 30),
                EqubResponse.class).getBody().id();
        String path = "/api/equbs/" + id;
        assertThat(post(ADMIN, path + "/open", "", String.class).getStatusCode()).isEqualTo(HttpStatus.OK);
        for (String member : new String[] {ABEBE, SARA, DAWIT}) {
            assertThat(post(member, path + "/join", "", String.class).getStatusCode()).isEqualTo(HttpStatus.CREATED);
        }

        ResponseEntity<EqubResponse> started = post(ADMIN, path + "/start", "", EqubResponse.class);

        assertThat(started.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(started.getBody().status()).isEqualTo(EqubStatus.ACTIVE);
        assertThat(started.getBody().startDate()).isEqualTo(LocalDate.of(2027, 1, 10));
        assertTurn(DAWIT, 1, LocalDate.of(2027, 2, 9));
        assertTurn(SARA, 2, LocalDate.of(2027, 3, 11));
        assertTurn(ABEBE, 3, LocalDate.of(2027, 4, 10));
        assertThat(get(ABEBE, path + "/rounds", RoundResponse[].class)).containsExactly(new RoundResponse(
                1, new MemberResponse(4L, "dawit"), RoundStatus.COLLECTING, LocalDate.of(2027, 2, 9), null));

        // The answer for payment-service. The ADMIN is not a member of this equb.
        String currentRound = "/internal/equbs/" + id + "/current-round";
        assertThat(get(ABEBE, currentRound, CurrentRoundResponse.class)).isEqualTo(new CurrentRoundResponse(
                EqubStatus.ACTIVE, 1, RoundStatus.COLLECTING, new BigDecimal("500.00"), true));
        assertThat(get(ADMIN, currentRound, CurrentRoundResponse.class).member()).isFalse();

        // A second click changes nothing.
        assertThat(post(ADMIN, path + "/start", "", String.class).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(get(ADMIN, path + "/rounds", RoundResponse[].class)).hasSize(1);
    }

    private void assertTurn(String member, int turn, LocalDate dueDate) {
        MyEqubResponse[] mine = get(member, "/api/equbs/mine", MyEqubResponse[].class);
        assertThat(mine).hasSize(1);
        assertThat(mine[0].payoutTurn()).isEqualTo(turn);
        assertThat(mine[0].payoutDueDate()).isEqualTo(dueDate);
    }
}
