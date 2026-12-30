package com.equb.equb.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.equb.equb.entity.Equb;
import com.equb.equb.entity.EqubStatus;
import com.equb.equb.entity.Membership;
import com.equb.equb.entity.Round;
import com.equb.equb.entity.RoundStatus;
import com.equb.equb.exception.RoundAlreadyPaidOutException;
import com.equb.equb.repository.EqubRepository;
import com.equb.equb.repository.MembershipRepository;
import com.equb.equb.repository.RoundRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PayoutTransactionTest {

    private static final Instant NOW = Instant.parse("2027-02-09T09:00:00Z");

    @Mock
    private EqubRepository equbRepository;

    @Mock
    private MembershipRepository membershipRepository;

    @Mock
    private RoundRepository roundRepository;

    private final Equb equb = new Equb("Family", new BigDecimal("500.00"), 2, 30, 1L);
    private final Membership abebe = new Membership(equb, 7L, "abebe");
    private final Membership sara = new Membership(equb, 8L, "sara");
    private final Round round = new Round(equb, 1, abebe, LocalDate.of(2027, 2, 9));

    private PayoutTransaction payoutTransaction;

    @BeforeEach
    void setUp() {
        equb.setStatus(EqubStatus.ACTIVE);
        equb.setStartDate(LocalDate.of(2027, 1, 10));
        when(equbRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(equb));
        when(roundRepository.findByEqubIdAndRoundNo(5L, 1)).thenReturn(Optional.of(round));
        payoutTransaction = new PayoutTransaction(equbRepository, membershipRepository, roundRepository,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void payoutClosesTheRoundAndOpensTheNextOneForTheNextTurn() {
        when(membershipRepository.findByEqubIdAndPayoutOrder(5L, 2)).thenReturn(Optional.of(sara));

        assertThat(payoutTransaction.payOut(5L, 1).status()).isEqualTo(RoundStatus.PAID_OUT);

        assertThat(round.getStatus()).isEqualTo(RoundStatus.PAID_OUT);
        assertThat(round.getPaidOutAt()).isEqualTo(NOW);
        assertThat(equb.getStatus()).isEqualTo(EqubStatus.ACTIVE);
        ArgumentCaptor<Round> next = ArgumentCaptor.forClass(Round.class);
        verify(roundRepository).save(next.capture());
        assertThat(next.getValue().getRoundNo()).isEqualTo(2);
        assertThat(next.getValue().getRecipient()).isSameAs(sara);
        assertThat(next.getValue().getStatus()).isEqualTo(RoundStatus.COLLECTING);
        assertThat(next.getValue().getDueDate()).isEqualTo(LocalDate.of(2027, 3, 11));
    }

    @Test
    void theLastPayoutCompletesTheEqub() {
        payoutTransaction.payOut(5L, 1);

        assertThat(round.getStatus()).isEqualTo(RoundStatus.PAID_OUT);
        assertThat(equb.getStatus()).isEqualTo(EqubStatus.COMPLETED);
        verify(roundRepository, never()).save(any());
    }

    @Test
    void aRoundThatIsAlreadyPaidOutIsNotPaidAgain() {
        Instant earlier = NOW.minusSeconds(1);
        round.payOut(earlier);

        assertThatThrownBy(() -> payoutTransaction.payOut(5L, 1)).isInstanceOf(RoundAlreadyPaidOutException.class);

        assertThat(round.getPaidOutAt()).isEqualTo(earlier);
        assertThat(equb.getStatus()).isEqualTo(EqubStatus.ACTIVE);
        verify(roundRepository, never()).save(any());
    }
}
