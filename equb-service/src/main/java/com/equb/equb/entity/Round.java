package com.equb.equb.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import java.time.Instant;
import java.time.LocalDate;

// One round of one equb. The recipient is the member who receives the pot in this round.
@Entity
@Table(name = "rounds", uniqueConstraints = @UniqueConstraint(columnNames = {"equb_id", "round_no"}))
public class Round {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "equb_id", nullable = false)
    private Equb equb;

    @Column(name = "round_no", nullable = false)
    private int roundNo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipient_id", nullable = false)
    private Membership recipient;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RoundStatus status;

    @Column(nullable = false)
    private LocalDate dueDate;

    // Empty until the pot is paid out.
    private Instant paidOutAt;

    // Stops two payouts of the same round at the same moment.
    @Version
    private long version;

    // JPA needs an empty constructor to build objects from table rows.
    protected Round() {
    }

    // A new round always starts by collecting payments.
    public Round(Equb equb, int roundNo, Membership recipient, LocalDate dueDate) {
        this.equb = equb;
        this.roundNo = roundNo;
        this.recipient = recipient;
        this.dueDate = dueDate;
        this.status = RoundStatus.COLLECTING;
    }

    public Long getId() {
        return id;
    }

    public Equb getEqub() {
        return equb;
    }

    public int getRoundNo() {
        return roundNo;
    }

    public Membership getRecipient() {
        return recipient;
    }

    public RoundStatus getStatus() {
        return status;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public Instant getPaidOutAt() {
        return paidOutAt;
    }

    // The status and the time always change together.
    public void payOut(Instant paidOutAt) {
        this.status = RoundStatus.PAID_OUT;
        this.paidOutAt = paidOutAt;
    }
}
