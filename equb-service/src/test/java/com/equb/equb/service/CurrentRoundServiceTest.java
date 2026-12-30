package com.equb.equb.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.equb.equb.client.PaymentClient;
import com.equb.equb.client.PaymentSummaryResponse;
import com.equb.equb.dto.CurrentRoundStatusResponse;
import com.equb.equb.dto.MemberPaymentResponse;
import com.equb.equb.dto.MemberResponse;
import com.equb.equb.dto.RoundResponse;
import com.equb.equb.entity.Equb;
import com.equb.equb.entity.EqubStatus;
import com.equb.equb.entity.Membership;
import com.equb.equb.entity.Round;
import com.equb.equb.entity.RoundStatus;
import com.equb.equb.exception.EqubNotFoundException;
import com.equb.equb.exception.NoCurrentRoundException;
import com.equb.equb.exception.NotAMemberException;
import com.equb.equb.exception.PaymentServiceUnavailableException;
import com.equb.equb.exception.PaymentsMissingException;
import com.equb.equb.exception.WrongEqubStateException;
import com.equb.equb.repository.EqubRepository;
import com.equb.equb.repository.MembershipRepository;
import com.equb.equb.repository.RoundRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CurrentRoundServiceTest {

    @Mock
    private EqubRepository equbRepository;

    @Mock
    private MembershipRepository membershipRepository;

    @Mock
    private RoundRepository roundRepository;

    @Mock
    private PaymentClient paymentClient;

    @Mock
    private PayoutTransaction payoutTransaction;

    @InjectMocks
    private CurrentRoundService currentRoundService;

    private static Equb equbWith(EqubStatus status) {
        Equb equb = new Equb("Family", new BigDecimal("500.00"), 3, 30, 1L);
        equb.setStatus(status);
        return equb;
    }

    // Equb 5 is in round 2. Its members are abebe (7) and sara (8).
    private void equbInRound2() {
        Equb equb = equbWith(EqubStatus.ACTIVE);
        Membership abebe = new Membership(equb, 7L, "abebe");
        Membership sara = new Membership(equb, 8L, "sara");
        when(equbRepository.findById(5L)).thenReturn(Optional.of(equb));
        when(membershipRepository.findByEqubIdOrderById(5L)).thenReturn(List.of(abebe, sara));
        when(roundRepository.findFirstByEqubIdOrderByRoundNoDesc(5L)).thenReturn(
                Optional.of(new Round(equb, 2, sara, LocalDate.of(2027, 3, 11))));
    }

    @Test
    void payoutPaysTheRoundThatWasChecked() {
        equbInRound2();
        when(paymentClient.summary(5L, 2)).thenReturn(new PaymentSummaryResponse(2, List.of(8L, 7L), null));
        RoundResponse paid = new RoundResponse(2, new MemberResponse(8L, "sara"), RoundStatus.PAID_OUT, null, null);
        when(payoutTransaction.payOut(5L, 2)).thenReturn(paid);

        assertThat(currentRoundService.payOut(5L)).isEqualTo(paid);
    }

    @Test
    void payoutFailsAndSaysHowManyPaymentsAreMissing() {
        equbInRound2();
        when(paymentClient.summary(5L, 2)).thenReturn(new PaymentSummaryResponse(1, List.of(7L), null));

        assertThatThrownBy(() -> currentRoundService.payOut(5L))
                .isInstanceOf(PaymentsMissingException.class)
                .hasMessage("1 of 2 members have no confirmed payment for this round");
        verifyNoInteractions(payoutTransaction);
    }

    @Test
    void payoutFailsWhenPaymentServiceIsDown() {
        equbInRound2();
        when(paymentClient.summary(5L, 2)).thenThrow(new PaymentServiceUnavailableException(new RuntimeException()));

        assertThatThrownBy(() -> currentRoundService.payOut(5L))
                .isInstanceOf(PaymentServiceUnavailableException.class);
        verifyNoInteractions(payoutTransaction);
    }

    @ParameterizedTest
    @EnumSource(value = EqubStatus.class, names = "ACTIVE", mode = EnumSource.Mode.EXCLUDE)
    void payoutFailsWhenTheEqubIsNotActive(EqubStatus status) {
        when(equbRepository.findById(5L)).thenReturn(Optional.of(equbWith(status)));

        assertThatThrownBy(() -> currentRoundService.payOut(5L))
                .isInstanceOf(WrongEqubStateException.class)
                .hasMessage("You cannot pay out this equb because it is " + status);
        verifyNoInteractions(paymentClient, payoutTransaction);
    }

    @Test
    void theAdminSeesWhoPaid() {
        equbInRound2();
        when(paymentClient.summary(5L, 2)).thenReturn(new PaymentSummaryResponse(1, List.of(8L), null));

        assertThat(currentRoundService.statusForAdmin(5L)).isEqualTo(
                new CurrentRoundStatusResponse(2, RoundStatus.COLLECTING, 1, 2, null, List.of(
                        new MemberPaymentResponse(7L, "abebe", false), new MemberPaymentResponse(8L, "sara", true))));
    }

    @Test
    void aMemberSeesTheCountAndTheirOwnStatus() {
        equbInRound2();
        when(paymentClient.summary(5L, 2)).thenReturn(new PaymentSummaryResponse(1, null, "REJECTED"));

        assertThat(currentRoundService.statusForMember(5L, 7L)).isEqualTo(
                new CurrentRoundStatusResponse(2, RoundStatus.COLLECTING, 1, 2, "REJECTED", null));
    }

    @Test
    void aUserWhoIsNotAMemberSeesNothing() {
        when(equbRepository.findById(5L)).thenReturn(Optional.of(equbWith(EqubStatus.ACTIVE)));
        when(membershipRepository.findByEqubIdOrderById(5L)).thenReturn(
                List.of(new Membership(null, 7L, "abebe")));

        assertThatThrownBy(() -> currentRoundService.statusForMember(5L, 9L)).isInstanceOf(NotAMemberException.class);
        verifyNoInteractions(paymentClient);
    }

    @Test
    void thereIsNoStatusBeforeTheStart() {
        when(equbRepository.findById(5L)).thenReturn(Optional.of(equbWith(EqubStatus.OPEN)));

        assertThatThrownBy(() -> currentRoundService.statusForAdmin(5L)).isInstanceOf(NoCurrentRoundException.class);
        verifyNoInteractions(paymentClient);
    }

    @Test
    void everyMethodFailsWhenTheEqubDoesNotExist() {
        assertThatThrownBy(() -> currentRoundService.payOut(9L)).isInstanceOf(EqubNotFoundException.class);
        assertThatThrownBy(() -> currentRoundService.statusForAdmin(9L)).isInstanceOf(EqubNotFoundException.class);
        assertThatThrownBy(() -> currentRoundService.statusForMember(9L, 7L))
                .isInstanceOf(EqubNotFoundException.class);
    }
}
