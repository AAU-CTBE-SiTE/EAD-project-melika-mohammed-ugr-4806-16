package com.equb.equb.service;

import com.equb.equb.client.PaymentClient;
import com.equb.equb.client.PaymentSummaryResponse;
import com.equb.equb.dto.CurrentRoundStatusResponse;
import com.equb.equb.dto.MemberPaymentResponse;
import com.equb.equb.dto.RoundResponse;
import com.equb.equb.entity.Equb;
import com.equb.equb.entity.EqubStatus;
import com.equb.equb.entity.Membership;
import com.equb.equb.entity.Round;
import com.equb.equb.exception.EqubNotFoundException;
import com.equb.equb.exception.NoCurrentRoundException;
import com.equb.equb.exception.NotAMemberException;
import com.equb.equb.exception.PaymentsMissingException;
import com.equb.equb.exception.WrongEqubStateException;
import com.equb.equb.repository.EqubRepository;
import com.equb.equb.repository.MembershipRepository;
import com.equb.equb.repository.RoundRepository;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

// Everything here asks payment-service, so no method is @Transactional. No lock and no database connection
// is held while the other service answers.
@Service
public class CurrentRoundService {

    private static final Logger log = LoggerFactory.getLogger(CurrentRoundService.class);

    // The word for a member without a payment. The other words come from payment-service.
    private static final String NOT_SUBMITTED = "NOT_SUBMITTED";

    private final EqubRepository equbRepository;
    private final MembershipRepository membershipRepository;
    private final RoundRepository roundRepository;
    private final PaymentClient paymentClient;
    private final PayoutTransaction payoutTransaction;

    public CurrentRoundService(EqubRepository equbRepository, MembershipRepository membershipRepository,
            RoundRepository roundRepository, PaymentClient paymentClient, PayoutTransaction payoutTransaction) {
        this.equbRepository = equbRepository;
        this.membershipRepository = membershipRepository;
        this.roundRepository = roundRepository;
        this.paymentClient = paymentClient;
        this.payoutTransaction = payoutTransaction;
    }

    public RoundResponse payOut(Long equbId) {
        Equb equb = findOrThrow(equbId);
        if (equb.getStatus() != EqubStatus.ACTIVE) {
            throw new WrongEqubStateException("pay out", equb.getStatus());
        }
        int roundNo = currentRound(equbId).getRoundNo();
        List<MemberPaymentResponse> members = memberPayments(equbId, roundNo);
        int missing = members.size() - countPaid(members);
        if (missing > 0) {
            throw new PaymentsMissingException(missing, members.size());
        }
        // This check stays true: a confirmed payment cannot change, and nobody can join an ACTIVE equb.
        // Only the round can change before the lock, so PayoutTransaction checks it again.
        RoundResponse paidOut = payoutTransaction.payOut(equbId, roundNo);
        log.info("Paid out round {} of equb {}", roundNo, equbId);
        return paidOut;
    }

    public CurrentRoundStatusResponse statusForAdmin(Long equbId) {
        findOrThrow(equbId);
        Round round = currentRound(equbId);
        List<MemberPaymentResponse> members = memberPayments(equbId, round.getRoundNo());
        return new CurrentRoundStatusResponse(round.getRoundNo(), round.getStatus(),
                countPaid(members), members.size(), null, members);
    }

    public CurrentRoundStatusResponse statusForMember(Long equbId, Long userId) {
        findOrThrow(equbId);
        List<Membership> members = membershipRepository.findByEqubIdOrderById(equbId);
        if (members.stream().noneMatch(member -> member.getUserId().equals(userId))) {
            throw new NotAMemberException();
        }
        Round round = currentRound(equbId);
        PaymentSummaryResponse summary = paymentClient.summary(equbId, round.getRoundNo());
        String ownStatus = summary.ownStatus() == null ? NOT_SUBMITTED : summary.ownStatus();
        return new CurrentRoundStatusResponse(round.getRoundNo(), round.getStatus(),
                summary.confirmedCount(), members.size(), ownStatus, null);
    }

    // Compares the ids and not only the count. Works only for an ADMIN, because a USER does not get the ids.
    private List<MemberPaymentResponse> memberPayments(Long equbId, int roundNo) {
        List<Membership> members = membershipRepository.findByEqubIdOrderById(equbId);
        List<Long> paidUserIds = paymentClient.summary(equbId, roundNo).confirmedUserIds();
        return members.stream()
                .map(member -> new MemberPaymentResponse(member.getUserId(), member.getUsername(),
                        paidUserIds.contains(member.getUserId())))
                .toList();
    }

    private static int countPaid(List<MemberPaymentResponse> members) {
        return (int) members.stream().filter(MemberPaymentResponse::paid).count();
    }

    private Equb findOrThrow(Long equbId) {
        return equbRepository.findById(equbId).orElseThrow(() -> new EqubNotFoundException(equbId));
    }

    private Round currentRound(Long equbId) {
        return roundRepository.findFirstByEqubIdOrderByRoundNoDesc(equbId).orElseThrow(NoCurrentRoundException::new);
    }
}
