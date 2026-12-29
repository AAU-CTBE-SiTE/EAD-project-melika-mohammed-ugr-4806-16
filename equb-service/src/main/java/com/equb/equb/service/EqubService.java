package com.equb.equb.service;

import com.equb.equb.config.EqubProperties;
import com.equb.equb.dto.CreateEqubRequest;
import com.equb.equb.dto.EqubDetailResponse;
import com.equb.equb.dto.EqubResponse;
import com.equb.equb.dto.MemberResponse;
import com.equb.equb.dto.PageResponse;
import com.equb.equb.entity.Equb;
import com.equb.equb.entity.EqubStatus;
import com.equb.equb.entity.Membership;
import com.equb.equb.exception.AlreadyMemberException;
import com.equb.equb.exception.EqubFullException;
import com.equb.equb.exception.EqubNotFoundException;
import com.equb.equb.exception.MemberLimitTooHighException;
import com.equb.equb.exception.WrongEqubStateException;
import com.equb.equb.repository.EqubRepository;
import com.equb.equb.repository.MembershipRepository;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EqubService {

    private final EqubRepository equbRepository;
    private final MembershipRepository membershipRepository;
    private final EqubProperties properties;

    public EqubService(EqubRepository equbRepository, MembershipRepository membershipRepository,
            EqubProperties properties) {
        this.equbRepository = equbRepository;
        this.membershipRepository = membershipRepository;
        this.properties = properties;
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
        return EqubResponse.from(equbRepository.save(equb));
    }

    // There is no save() in open and cancel. Hibernate saves a changed entity when the transaction ends.
    @Transactional
    public EqubResponse open(Long id) {
        Equb equb = findOrThrow(id);
        if (equb.getStatus() != EqubStatus.DRAFT) {
            throw new WrongEqubStateException("open", equb.getStatus());
        }
        equb.setStatus(EqubStatus.OPEN);
        return EqubResponse.from(equb);
    }

    @Transactional
    public EqubResponse cancel(Long id) {
        Equb equb = findOrThrow(id);
        if (equb.getStatus() != EqubStatus.DRAFT && equb.getStatus() != EqubStatus.OPEN) {
            throw new WrongEqubStateException("cancel", equb.getStatus());
        }
        equb.setStatus(EqubStatus.CANCELLED);
        return EqubResponse.from(equb);
    }

    @Transactional
    public MemberResponse join(Long id, Long userId, String username) {
        // The lock comes before the count. A second join waits here, and then counts the first one too.
        Equb equb = equbRepository.findByIdForUpdate(id).orElseThrow(() -> new EqubNotFoundException(id));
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

    public EqubDetailResponse findEqub(Long id) {
        Equb equb = findOrThrow(id);
        List<MemberResponse> members = membershipRepository.findByEqubIdOrderById(id).stream()
                .map(MemberResponse::from)
                .toList();
        return new EqubDetailResponse(EqubResponse.from(equb), members);
    }

    // status may be null, which means all statuses.
    public PageResponse<EqubResponse> findEqubs(EqubStatus status, int page, int size) {
        // A fixed order, so that no equb is repeated or missed between two pages.
        Pageable pageable = PageRequest.of(page, size, Sort.by("id"));
        Page<Equb> equbs = status == null
                ? equbRepository.findAll(pageable)
                : equbRepository.findByStatus(status, pageable);
        return PageResponse.from(equbs.map(EqubResponse::from));
    }

    private Equb findOrThrow(Long id) {
        return equbRepository.findById(id).orElseThrow(() -> new EqubNotFoundException(id));
    }
}
