package com.equb.equb.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "equbs")
public class Equb {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    // BigDecimal is exact. A double cannot store values such as 0.10 exactly.
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal contributionAmount;

    @Column(nullable = false)
    private int memberLimit;

    @Column(nullable = false)
    private int roundDays;

    // Empty until the ADMIN starts the equb.
    private LocalDate startDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EqubStatus status;

    // The id of the ADMIN. The users table is in another database, so this cannot be a foreign key.
    @Column(nullable = false)
    private Long createdBy;

    // Hibernate adds 1 on each update. An update that started from an old version fails.
    @Version
    private long version;

    // JPA needs an empty constructor to build objects from table rows.
    protected Equb() {
    }

    // A new equb always starts as DRAFT.
    public Equb(String name, BigDecimal contributionAmount, int memberLimit, int roundDays, Long createdBy) {
        this.name = name;
        this.contributionAmount = contributionAmount;
        this.memberLimit = memberLimit;
        this.roundDays = roundDays;
        this.createdBy = createdBy;
        this.status = EqubStatus.DRAFT;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public BigDecimal getContributionAmount() {
        return contributionAmount;
    }

    public int getMemberLimit() {
        return memberLimit;
    }

    public int getRoundDays() {
        return roundDays;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    // Round 1 ends roundDays after the start, round 2 ends 2 x roundDays after it, and so on.
    public LocalDate dueDateOf(int roundNo) {
        return startDate.plusDays((long) roundNo * roundDays);
    }

    public EqubStatus getStatus() {
        return status;
    }

    public void setStatus(EqubStatus status) {
        this.status = status;
    }

    public Long getCreatedBy() {
        return createdBy;
    }
}
