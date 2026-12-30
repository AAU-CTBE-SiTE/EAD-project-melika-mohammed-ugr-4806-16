package com.equb.equb.repository;

import com.equb.equb.entity.Round;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RoundRepository extends JpaRepository<Round, Long> {

    // "join fetch" also reads each recipient in the same query.
    @Query("select r from Round r join fetch r.recipient where r.equb.id = :equbId order by r.roundNo")
    List<Round> findByEqubIdWithRecipient(@Param("equbId") Long equbId);

    Optional<Round> findByEqubIdAndRoundNo(Long equbId, int roundNo);

    // The newest round is the current one, because a new round starts only after the last one is paid out.
    Optional<Round> findFirstByEqubIdOrderByRoundNoDesc(Long equbId);
}
