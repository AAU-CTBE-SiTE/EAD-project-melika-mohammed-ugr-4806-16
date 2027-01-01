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

    // Counts the paid rounds of many equbs in one query. An equb without a paid round has no row.
    @Query("""
            select new com.equb.equb.repository.EqubCount(r.equb.id, count(r))
            from Round r where r.equb.id in :equbIds and r.status = PAID_OUT group by r.equb.id""")
    List<EqubCount> countPaidRounds(@Param("equbIds") List<Long> equbIds);

    Optional<Round> findByEqubIdAndRoundNo(Long equbId, int roundNo);

    // The newest round is the current one, because a new round starts only after the last one is paid out.
    Optional<Round> findFirstByEqubIdOrderByRoundNoDesc(Long equbId);
}
