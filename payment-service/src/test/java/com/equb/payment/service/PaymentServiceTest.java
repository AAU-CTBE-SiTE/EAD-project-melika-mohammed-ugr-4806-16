package com.equb.payment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.equb.payment.client.CurrentRoundResponse;
import com.equb.payment.client.EqubClient;
import com.equb.payment.dto.PaymentResponse;
import com.equb.payment.dto.PaymentSummaryResponse;
import com.equb.payment.dto.SubmitPaymentRequest;
import com.equb.payment.entity.Payment;
import com.equb.payment.entity.PaymentStatus;
import com.equb.payment.exception.EqubServiceUnavailableException;
import com.equb.payment.exception.NotAMemberException;
import com.equb.payment.exception.NotCollectingException;
import com.equb.payment.exception.PaymentAlreadyExistsException;
import com.equb.payment.exception.PaymentNotFoundException;
import com.equb.payment.exception.WrongAmountException;
import com.equb.payment.exception.WrongPaymentStateException;
import com.equb.payment.repository.PaymentRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    private static final Instant NOW = Instant.parse("2027-01-10T09:00:00Z");
    private static final Instant YESTERDAY = Instant.parse("2027-01-09T09:00:00Z");
    private static final BigDecimal AMOUNT = new BigDecimal("500.00");
    private static final SubmitPaymentRequest REQUEST = new SubmitPaymentRequest(5L, AMOUNT, "TX-2");

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private EqubClient equbClient;

    private PaymentService paymentService;

    @BeforeEach
    void setUp() {
        paymentService = new PaymentService(paymentRepository, equbClient, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private void equbAnswers(String equbStatus, String roundStatus, boolean member) {
        when(equbClient.currentRound(5L)).thenReturn(
                new CurrentRoundResponse(equbStatus, 3, roundStatus, AMOUNT, member));
    }

    // Round 3 of equb 5, submitted yesterday by abebe.
    private static Payment paymentWith(PaymentStatus status) {
        Payment payment = new Payment(5L, 3, 7L, "abebe", AMOUNT, "TX-1", YESTERDAY);
        if (status != PaymentStatus.SUBMITTED) {
            payment.decide(status, 1L, YESTERDAY);
        }
        return payment;
    }

    private void expectNothingSaved(SubmitPaymentRequest request, Class<? extends Exception> error) {
        assertThatThrownBy(() -> paymentService.submit(request, 7L, "abebe")).isInstanceOf(error);
        verify(paymentRepository, never()).save(any());
    }

    // --- Submit ---

    @Test
    void submitSavesThePaymentWithTheRoundFromEqubService() {
        equbAnswers("ACTIVE", "COLLECTING", true);
        when(paymentRepository.save(any(Payment.class))).thenAnswer(call -> call.getArgument(0));

        assertThat(paymentService.submit(REQUEST, 7L, "abebe")).isEqualTo(new PaymentResponse(
                null, 5L, 3, 7L, "abebe", AMOUNT, "TX-2", PaymentStatus.SUBMITTED, NOW, null, null));
    }

    @Test
    void submitFailsWhenTheEqubIsNotActive() {
        when(equbClient.currentRound(5L)).thenReturn(new CurrentRoundResponse("OPEN", null, null, AMOUNT, true));

        expectNothingSaved(REQUEST, NotCollectingException.class);
    }

    @Test
    void submitFailsWhenTheRoundIsPaidOut() {
        equbAnswers("ACTIVE", "PAID_OUT", true);

        expectNothingSaved(REQUEST, NotCollectingException.class);
    }

    @Test
    void submitFailsWhenTheEqubIsCompleted() {
        equbAnswers("COMPLETED", "COLLECTING", true);

        expectNothingSaved(REQUEST, NotCollectingException.class);
    }

    @Test
    void submitFailsWhenTheCallerIsNotAMember() {
        equbAnswers("ACTIVE", "COLLECTING", false);

        expectNothingSaved(REQUEST, NotAMemberException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"499.99", "500.01"})
    void submitFailsWhenTheAmountIsWrongByOneCent(String amount) {
        equbAnswers("ACTIVE", "COLLECTING", true);

        expectNothingSaved(new SubmitPaymentRequest(5L, new BigDecimal(amount), "TX-2"), WrongAmountException.class);
    }

    // BigDecimal.equals says that 500 and 500.00 are different. compareTo says that they are the same.
    @Test
    void submitAccepts500For500_00() {
        equbAnswers("ACTIVE", "COLLECTING", true);
        when(paymentRepository.save(any(Payment.class))).thenAnswer(call -> call.getArgument(0));

        assertThat(paymentService.submit(new SubmitPaymentRequest(5L, new BigDecimal("500"), "TX-2"), 7L, "abebe")
                .status()).isEqualTo(PaymentStatus.SUBMITTED);
    }

    @Test
    void submitFailsWhenEqubServiceIsDown() {
        when(equbClient.currentRound(5L)).thenThrow(new EqubServiceUnavailableException(new RuntimeException()));

        expectNothingSaved(REQUEST, EqubServiceUnavailableException.class);
    }

    @Test
    void aRejectedPaymentGoesBackToSubmittedWithTheNewData() {
        equbAnswers("ACTIVE", "COLLECTING", true);
        Payment rejected = paymentWith(PaymentStatus.REJECTED);
        when(paymentRepository.findByEqubIdAndRoundNoAndUserId(5L, 3, 7L)).thenReturn(Optional.of(rejected));
        when(paymentRepository.save(rejected)).thenReturn(rejected);

        assertThat(paymentService.submit(REQUEST, 7L, "abebe")).isEqualTo(new PaymentResponse(
                null, 5L, 3, 7L, "abebe", AMOUNT, "TX-2", PaymentStatus.SUBMITTED, NOW, null, null));
    }

    @ParameterizedTest
    @EnumSource(value = PaymentStatus.class, names = "REJECTED", mode = EnumSource.Mode.EXCLUDE)
    void submitFailsWhenThePaymentIsWaitingOrConfirmed(PaymentStatus status) {
        equbAnswers("ACTIVE", "COLLECTING", true);
        when(paymentRepository.findByEqubIdAndRoundNoAndUserId(5L, 3, 7L))
                .thenReturn(Optional.of(paymentWith(status)));

        expectNothingSaved(REQUEST, PaymentAlreadyExistsException.class);
    }

    @Test
    void submitFailsWhenAnotherRequestSavedTheSamePaymentFirst() {
        equbAnswers("ACTIVE", "COLLECTING", true);
        when(paymentRepository.save(any())).thenThrow(new DataIntegrityViolationException("unique"));

        assertThatThrownBy(() -> paymentService.submit(REQUEST, 7L, "abebe"))
                .isInstanceOf(PaymentAlreadyExistsException.class);
    }

    // --- Confirm and reject ---

    @Test
    void confirmAndRejectSaveWhoDecidedAndWhen() {
        Payment first = paymentWith(PaymentStatus.SUBMITTED);
        Payment second = paymentWith(PaymentStatus.SUBMITTED);
        when(paymentRepository.findById(10L)).thenReturn(Optional.of(first));
        when(paymentRepository.findById(11L)).thenReturn(Optional.of(second));

        paymentService.confirm(10L, 1L);
        paymentService.reject(11L, 1L);

        assertThat(first.getStatus()).isEqualTo(PaymentStatus.CONFIRMED);
        assertThat(second.getStatus()).isEqualTo(PaymentStatus.REJECTED);
        assertThat(first.getDecidedBy()).isEqualTo(1L);
        assertThat(first.getDecidedAt()).isEqualTo(NOW);
    }

    @ParameterizedTest
    @EnumSource(value = PaymentStatus.class, names = "SUBMITTED", mode = EnumSource.Mode.EXCLUDE)
    void aDecidedPaymentCannotBeDecidedAgain(PaymentStatus status) {
        Payment payment = paymentWith(status);
        when(paymentRepository.findById(10L)).thenReturn(Optional.of(payment));

        assertThatThrownBy(() -> paymentService.confirm(10L, 2L))
                .isInstanceOf(WrongPaymentStateException.class)
                .hasMessage("You cannot confirm this payment because it is " + status);
        assertThatThrownBy(() -> paymentService.reject(10L, 2L)).isInstanceOf(WrongPaymentStateException.class);
        assertThat(payment.getStatus()).isEqualTo(status);
        assertThat(payment.getDecidedBy()).isEqualTo(1L);
    }

    @Test
    void aMissingPaymentCannotBeDecided() {
        assertThatThrownBy(() -> paymentService.confirm(9L, 1L)).isInstanceOf(PaymentNotFoundException.class);
        assertThatThrownBy(() -> paymentService.reject(9L, 1L)).isInstanceOf(PaymentNotFoundException.class);
    }

    // --- Summary ---

    @Test
    void theAdminGetsTheUserIdsAndAUserOnlyTheirOwnStatus() {
        when(paymentRepository.findUserIds(5L, 3, PaymentStatus.CONFIRMED)).thenReturn(List.of(8L, 9L));
        when(paymentRepository.findByEqubIdAndRoundNoAndUserId(5L, 3, 7L))
                .thenReturn(Optional.of(paymentWith(PaymentStatus.REJECTED)));

        assertThat(paymentService.summaryForAdmin(5L, 3))
                .isEqualTo(new PaymentSummaryResponse(2, List.of(8L, 9L), null));
        assertThat(paymentService.summaryForUser(5L, 3, 7L))
                .isEqualTo(new PaymentSummaryResponse(2, null, PaymentStatus.REJECTED));
        assertThat(paymentService.summaryForUser(5L, 3, 6L)).isEqualTo(new PaymentSummaryResponse(2, null, null));
    }
}
