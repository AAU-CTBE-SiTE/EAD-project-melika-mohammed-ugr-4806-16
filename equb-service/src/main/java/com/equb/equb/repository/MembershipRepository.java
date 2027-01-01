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

    // Counts the members of many equbs in one query. An equb without members has no row.
    @Query("""
            select new com.equb.equb.repository.EqubCount(m.equb.id, count(m))
            from Membership m where m.equb.id in :equbIds group by m.equb.id""")
    List<EqubCount> countMembers(@Param("equbIds") List<Long> equbIds);

    List<Membership> findByEqubIdOrderById(Long equbId);

    Optional<Membership> findByEqubIdAndPayoutOrder(Long equbId, int payoutOrder);

    // "join fetch" also reads each equb in the same query.
    @Query("select m from Membership m join fetch m.equb where m.userId = :userId order by m.id")
    List<Membership> findByUserIdWithEqub(@Param("userId") Long userId);
}
