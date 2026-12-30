package com.equb.payment.service;

import com.equb.payment.client.CurrentRoundResponse;
import com.equb.payment.client.EqubClient;
import com.equb.payment.dto.PageResponse;
import com.equb.payment.dto.PaymentResponse;
import com.equb.payment.dto.PaymentSummaryResponse;
import com.equb.payment.dto.SubmitPaymentRequest;
import com.equb.payment.entity.Payment;
import com.equb.payment.entity.PaymentStatus;
import com.equb.payment.exception.NotAMemberException;
import com.equb.payment.exception.NotCollectingException;
import com.equb.payment.exception.PaymentAlreadyExistsException;
import com.equb.payment.exception.PaymentNotFoundException;
import com.equb.payment.exception.WrongAmountException;
import com.equb.payment.exception.WrongPaymentStateException;
import com.equb.payment.repository.PaymentRepository;
import java.time.Clock;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentRepository paymentRepository;
    private final EqubClient equbClient;
    private final Clock clock;

    public PaymentService(PaymentRepository paymentRepository, EqubClient equbClient, Clock clock) {
        this.paymentRepository = paymentRepository;
        this.equbClient = equbClient;
        this.clock = clock;
    }

    // Not @Transactional, so no database connection is held while equb-service answers.
    // That is why save() is needed here also for a changed payment.
    public PaymentResponse submit(SubmitPaymentRequest request, Long userId, String username) {
        CurrentRoundResponse round = equbClient.currentRound(request.equbId());
        if (!round.isCollecting()) {
            throw new NotCollectingException();
        }
        if (!round.member()) {
            throw new NotAMemberException();
        }
        // compareTo, because equals says that 500 and 500.00 are different.
        if (request.amount().compareTo(round.contributionAmount()) != 0) {
            throw new WrongAmountException(round.contributionAmount());
        }

        Payment payment = paymentRepository
                .findByEqubIdAndRoundNoAndUserId(request.equbId(), round.roundNo(), userId)
                .orElse(null);
        if (payment == null) {
            return PaymentResponse.from(saveNew(new Payment(request.equbId(), round.roundNo(), userId, username,
                    request.amount(), request.reference(), clock.instant())));
        }
        if (payment.getStatus() != PaymentStatus.REJECTED) {
            throw new PaymentAlreadyExistsException();
        }
        payment.submit(request.amount(), request.reference(), clock.instant());
        return PaymentResponse.from(paymentRepository.save(payment));
    }

    // Two requests at the same moment can both find no payment. The unique rule then stops the second one.
    private Payment saveNew(Payment payment) {
        try {
            return paymentRepository.save(payment);
        } catch (DataIntegrityViolationException ex) {
            throw new PaymentAlreadyExistsException();
        }
    }

    @Transactional
    public PaymentResponse confirm(Long id, Long adminId) {
        return decide(id, adminId, "confirm", PaymentStatus.CONFIRMED);
    }

    @Transactional
    public PaymentResponse reject(Long id, Long adminId) {
        return decide(id, adminId, "reject", PaymentStatus.REJECTED);
    }

    // There is no save(). Hibernate saves a changed entity when the transaction ends.
    private PaymentResponse decide(Long id, Long adminId, String action, PaymentStatus decision) {
        Payment payment = paymentRepository.findById(id).orElseThrow(() -> new PaymentNotFoundException(id));
        if (payment.getStatus() != PaymentStatus.SUBMITTED) {
            throw new WrongPaymentStateException(action, payment.getStatus());
        }
        payment.decide(decision, adminId, clock.instant());
        return PaymentResponse.from(payment);
    }

    // Each filter may be null. userId null means the payments of every user.
    public PageResponse<PaymentResponse> findPayments(Long userId, Long equbId, PaymentStatus status,
            int page, int size) {
        // A fixed order, so that no payment is repeated or missed between two pages.
        Pageable pageable = PageRequest.of(page, size, Sort.by("id"));
        return PageResponse.from(paymentRepository.search(userId, equbId, status, pageable)
                .map(PaymentResponse::from));
    }

    public PaymentSummaryResponse summaryForAdmin(Long equbId, int roundNo) {
        List<Long> userIds = paymentRepository.findUserIds(equbId, roundNo, PaymentStatus.CONFIRMED);
        log.info("Round {} of equb {} has {} confirmed payments", roundNo, equbId, userIds.size());
        return new PaymentSummaryResponse(userIds.size(), userIds, null);
    }

    // A USER may know how many members paid, but not who.
    public PaymentSummaryResponse summaryForUser(Long equbId, int roundNo, Long userId) {
        int confirmedCount = paymentRepository.findUserIds(equbId, roundNo, PaymentStatus.CONFIRMED).size();
        PaymentStatus ownStatus = paymentRepository.findByEqubIdAndRoundNoAndUserId(equbId, roundNo, userId)
                .map(Payment::getStatus)
                .orElse(null);
        return new PaymentSummaryResponse(confirmedCount, null, ownStatus);
    }
}
