package com.equb.equb.service;

import com.equb.equb.config.EqubProperties;
import com.equb.equb.dto.CreateEqubRequest;
import com.equb.equb.dto.CurrentRoundResponse;
import com.equb.equb.dto.EqubDetailResponse;
import com.equb.equb.dto.EqubResponse;
import com.equb.equb.dto.MemberResponse;
import com.equb.equb.dto.MyEqubResponse;
import com.equb.equb.dto.PageResponse;
import com.equb.equb.dto.RoundResponse;
import com.equb.equb.entity.Equb;
import com.equb.equb.entity.EqubStatus;
import com.equb.equb.entity.Membership;
import com.equb.equb.entity.Round;
import com.equb.equb.exception.AlreadyMemberException;
import com.equb.equb.exception.EqubFullException;
import com.equb.equb.exception.EqubNotFoundException;
import com.equb.equb.exception.MemberLimitTooHighException;
import com.equb.equb.exception.NotEnoughMembersException;
import com.equb.equb.exception.WrongEqubStateException;
import com.equb.equb.repository.EqubCount;
import com.equb.equb.repository.EqubRepository;
import com.equb.equb.repository.MembershipRepository;
import com.equb.equb.repository.RoundRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EqubService {

    private static final int MIN_MEMBERS_TO_START = 2;

    private final EqubRepository equbRepository;
    private final MembershipRepository membershipRepository;
    private final RoundRepository roundRepository;
    private final EqubProperties properties;
    private final MemberShuffler memberShuffler;
    private final Clock clock;

    public EqubService(EqubRepository equbRepository, MembershipRepository membershipRepository,
            RoundRepository roundRepository, EqubProperties properties, MemberShuffler memberShuffler, Clock clock) {
        this.equbRepository = equbRepository;
        this.membershipRepository = membershipRepository;
        this.roundRepository = roundRepository;
        this.properties = properties;
        this.memberShuffler = memberShuffler;
        this.clock = clock;
    }

    @Transactional
    public EqubResponse create(CreateEqubRequest request, Long adminId) {
        // Read on each call, so a changed setting is used at once.
        int maxMembers = properties.getMaxMembers();
        if (request.memberLimit() > maxMembers) {
            throw new MemberLimitTooHighException(maxMembers);
        }
        Equb equb = new Equb(request.name(), request.contributionAmount(),
                request.memberLimit(), request.roundDays(), adminId);
        // A new equb has no members and no rounds yet.
        return EqubResponse.from(equbRepository.save(equb), 0, 0);
    }

    // There is no save() in open and cancel. Hibernate saves a changed entity when the transaction ends.
    @Transactional
    public EqubResponse open(Long id) {
        Equb equb = findOrThrow(id);
        if (equb.getStatus() != EqubStatus.DRAFT) {
            throw new WrongEqubStateException("open", equb.getStatus());
        }
        equb.setStatus(EqubStatus.OPEN);
        return toResponse(equb);
    }

    @Transactional
    public EqubResponse cancel(Long id) {
        Equb equb = findOrThrow(id);
        if (equb.getStatus() != EqubStatus.DRAFT && equb.getStatus() != EqubStatus.OPEN) {
            throw new WrongEqubStateException("cancel", equb.getStatus());
        }
        equb.setStatus(EqubStatus.CANCELLED);
        return toResponse(equb);
    }

    @Transactional
    public MemberResponse join(Long id, Long userId, String username) {
        // The lock comes before the count. A second join waits here, and then counts the first one too.
        Equb equb = findAndLockOrThrow(id);
        if (equb.getStatus() != EqubStatus.OPEN) {
            throw new WrongEqubStateException("join", equb.getStatus());
        }
        if (membershipRepository.existsByEqubIdAndUserId(id, userId)) {
            throw new AlreadyMemberException();
        }
        if (membershipRepository.countByEqubId(id) >= equb.getMemberLimit()) {
            throw new EqubFullException(equb.getMemberLimit());
        }
        return MemberResponse.from(membershipRepository.save(new Membership(equb, userId, username)));
    }

    @Transactional
    public EqubResponse start(Long id) {
        // The same lock as in join, so nobody can join while the turns are given out.
        Equb equb = findAndLockOrThrow(id);
        if (equb.getStatus() != EqubStatus.OPEN) {
            throw new WrongEqubStateException("start", equb.getStatus());
        }
        List<Membership> members = new ArrayList<>(membershipRepository.findByEqubIdOrderById(id));
        if (members.size() < MIN_MEMBERS_TO_START) {
            throw new NotEnoughMembersException(MIN_MEMBERS_TO_START, members.size());
        }

        memberShuffler.shuffle(members);
        for (int i = 0; i < members.size(); i++) {
            members.get(i).setPayoutOrder(i + 1);
        }
        equb.setStartDate(LocalDate.now(clock));
        equb.setStatus(EqubStatus.ACTIVE);
        // The first member of the shuffled list has turn 1.
        roundRepository.save(new Round(equb, 1, members.get(0), equb.dueDateOf(1)));
        return EqubResponse.from(equb, members.size(), 0);
    }

    // The list is empty until the equb starts.
    public List<RoundResponse> findRounds(Long id) {
        if (!equbRepository.existsById(id)) {
            throw new EqubNotFoundException(id);
        }
        return roundRepository.findByEqubIdWithRecipient(id).stream().map(RoundResponse::from).toList();
    }

    public CurrentRoundResponse findCurrentRound(Long id, Long userId) {
        Equb equb = findOrThrow(id);
        Round round = roundRepository.findFirstByEqubIdOrderByRoundNoDesc(id).orElse(null);
        return new CurrentRoundResponse(
                equb.getStatus(),
                round == null ? null : round.getRoundNo(),
                round == null ? null : round.getStatus(),
                equb.getContributionAmount(),
                membershipRepository.existsByEqubIdAndUserId(id, userId));
    }

    public List<MyEqubResponse> findMyEqubs(Long userId) {
        List<Membership> mine = membershipRepository.findByUserIdWithEqub(userId);
        List<EqubResponse> equbs = toResponses(mine.stream().map(Membership::getEqub).toList());
        List<MyEqubResponse> result = new ArrayList<>();
        // Both lists have the same order.
        for (int i = 0; i < mine.size(); i++) {
            result.add(toMyEqub(mine.get(i), equbs.get(i)));
        }
        return result;
    }

    private static MyEqubResponse toMyEqub(Membership membership, EqubResponse equb) {
        Integer turn = membership.getPayoutOrder();
        // Turn 3 is paid in round 3, so the turn is also the round number.
        LocalDate dueDate = turn == null ? null : membership.getEqub().dueDateOf(turn);
        return new MyEqubResponse(equb, turn, dueDate);
    }

    public EqubDetailResponse findEqub(Long id) {
        Equb equb = findOrThrow(id);
        List<MemberResponse> members = membershipRepository.findByEqubIdOrderById(id).stream()
                .map(MemberResponse::from)
                .toList();
        return new EqubDetailResponse(toResponse(equb), members);
    }

    // status may be null, which means all statuses.
    public PageResponse<EqubResponse> findEqubs(EqubStatus status, int page, int size) {
        // The newest equb first, because the newest has the highest id. Two equbs never have the same id,
        // so the order between two pages is always clear.
        Pageable pageable = PageRequest.of(page, size, Sort.by("id").descending());
        Page<Equb> equbs = status == null
                ? equbRepository.findAll(pageable)
                : equbRepository.findByStatus(status, pageable);
        return PageResponse.from(new PageImpl<>(toResponses(equbs.getContent()), pageable, equbs.getTotalElements()));
    }

    private EqubResponse toResponse(Equb equb) {
        return toResponses(List.of(equb)).get(0);
    }

    // Two grouped queries for the whole list, and not two more queries for each equb.
    private List<EqubResponse> toResponses(List<Equb> equbs) {
        List<Long> ids = equbs.stream().map(Equb::getId).toList();
        Map<Long, Integer> members = toMap(membershipRepository.countMembers(ids));
        Map<Long, Integer> paidRounds = toMap(roundRepository.countPaidRounds(ids));
        return equbs.stream()
                .map(equb -> EqubResponse.from(equb, members.getOrDefault(equb.getId(), 0),
                        paidRounds.getOrDefault(equb.getId(), 0)))
                .toList();
    }

    private static Map<Long, Integer> toMap(List<EqubCount> counts) {
        return counts.stream().collect(Collectors.toMap(EqubCount::equbId, row -> (int) row.count()));
    }

    private Equb findOrThrow(Long id) {
        return equbRepository.findById(id).orElseThrow(() -> new EqubNotFoundException(id));
    }

    private Equb findAndLockOrThrow(Long id) {
        return equbRepository.findByIdForUpdate(id).orElseThrow(() -> new EqubNotFoundException(id));
    }
}
