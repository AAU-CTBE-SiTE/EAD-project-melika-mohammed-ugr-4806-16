package com.equb.equb.repository;

import com.equb.equb.entity.Membership;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MembershipRepository extends JpaRepository<Membership, Long> {

    boolean existsByEqubIdAndUserId(Long equbId, Long userId);

    long countByEqubId(Long equbId);

    List<Membership> findByEqubIdOrderById(Long equbId);

    Optional<Membership> findByEqubIdAndPayoutOrder(Long equbId, int payoutOrder);

    // "join fetch" also reads each equb in the same query.
    @Query("select m from Membership m join fetch m.equb where m.userId = :userId order by m.id")
    List<Membership> findByUserIdWithEqub(@Param("userId") Long userId);
}
