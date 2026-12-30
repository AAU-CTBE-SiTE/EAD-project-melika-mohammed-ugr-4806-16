package com.equb.equb.service;

import com.equb.equb.dto.RoundResponse;
import com.equb.equb.entity.Equb;
import com.equb.equb.entity.EqubStatus;
import com.equb.equb.entity.Membership;
import com.equb.equb.entity.Round;
import com.equb.equb.entity.RoundStatus;
import com.equb.equb.exception.EqubNotFoundException;
import com.equb.equb.exception.RoundAlreadyPaidOutException;
import com.equb.equb.repository.EqubRepository;
import com.equb.equb.repository.MembershipRepository;
import com.equb.equb.repository.RoundRepository;
import java.time.Clock;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

// The part of a payout that changes the database. It is a class of its own, because @Transactional works only
// when another bean calls the method. A call inside the same class would skip it.
@Component
public class PayoutTransaction {

    private final EqubRepository equbRepository;
    private final MembershipRepository membershipRepository;
    private final RoundRepository roundRepository;
    private final Clock clock;

    public PayoutTransaction(EqubRepository equbRepository, MembershipRepository membershipRepository,
            RoundRepository roundRepository, Clock clock) {
        this.equbRepository = equbRepository;
        this.membershipRepository = membershipRepository;
        this.roundRepository = roundRepository;
        this.clock = clock;
    }

    // roundNo is the round whose payments were checked. Everything here is saved together, or nothing is.
    @Transactional
    public RoundResponse payOut(Long equbId, int roundNo) {
        // A second payout of the same equb waits here, and then sees that the round is already paid out.
        Equb equb = equbRepository.findByIdForUpdate(equbId).orElseThrow(() -> new EqubNotFoundException(equbId));
        Round round = roundRepository.findByEqubIdAndRoundNo(equbId, roundNo)
                .filter(found -> found.getStatus() == RoundStatus.COLLECTING)
                .orElseThrow(() -> new RoundAlreadyPaidOutException(roundNo));

        round.payOut(clock.instant());
        // Turn 3 is paid in round 3. When nobody has the next turn, every member has received the pot.
        Optional<Membership> next = membershipRepository.findByEqubIdAndPayoutOrder(equbId, roundNo + 1);
        if (next.isPresent()) {
            roundRepository.save(new Round(equb, roundNo + 1, next.get(), equb.dueDateOf(roundNo + 1)));
        } else {
            equb.setStatus(EqubStatus.COMPLETED);
        }
        return RoundResponse.from(round);
    }
}
