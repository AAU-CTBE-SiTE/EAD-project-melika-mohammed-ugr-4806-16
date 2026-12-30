package com.equb.payment.repository;

import com.equb.payment.entity.Payment;
import com.equb.payment.entity.PaymentStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByEqubIdAndRoundNoAndUserId(Long equbId, int roundNo, Long userId);

    // A filter that is null is not used.
    @Query("""
            select p from Payment p
            where (:userId is null or p.userId = :userId)
              and (:equbId is null or p.equbId = :equbId)
              and (:status is null or p.status = :status)
            """)
    Page<Payment> search(@Param("userId") Long userId, @Param("equbId") Long equbId,
            @Param("status") PaymentStatus status, Pageable pageable);

    @Query("""
            select p.userId from Payment p
            where p.equbId = :equbId and p.roundNo = :roundNo and p.status = :status
            order by p.userId
            """)
    List<Long> findUserIds(@Param("equbId") Long equbId, @Param("roundNo") int roundNo,
            @Param("status") PaymentStatus status);
}
