package com.equb.equb.repository;

import com.equb.equb.entity.Membership;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MembershipRepository extends JpaRepository<Membership, Long> {

    boolean existsByEqubIdAndUserId(Long equbId, Long userId);

    long countByEqubId(Long equbId);

    List<Membership> findByEqubIdOrderById(Long equbId);
}
