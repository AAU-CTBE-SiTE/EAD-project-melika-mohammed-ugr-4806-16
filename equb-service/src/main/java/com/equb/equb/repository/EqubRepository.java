package com.equb.equb.repository;

import com.equb.equb.entity.Equb;
import com.equb.equb.entity.EqubStatus;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EqubRepository extends JpaRepository<Equb, Long> {

    Page<Equb> findByStatus(EqubStatus status, Pageable pageable);

    // Locks the row until the transaction ends. A second request for the same equb waits here.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Equb e where e.id = :id")
    Optional<Equb> findByIdForUpdate(@Param("id") Long id);
}
