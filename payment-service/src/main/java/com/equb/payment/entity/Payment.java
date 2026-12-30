package com.equb.payment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;

// The payment of one member for one round. The database also refuses a second one.
@Entity
@Table(name = "payments", uniqueConstraints =
        @UniqueConstraint(columnNames = {"equb_id", "round_no", "user_id"}))
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Equbs and users are in other databases, so these are plain ids and not foreign keys.
    @Column(name = "equb_id", nullable = false)
    private Long equbId;

    @Column(name = "round_no", nullable = false)
    private int roundNo;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false, length = 50)
    private String username;

    // BigDecimal is exact. A double cannot store values such as 0.10 exactly.
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    // The number of the bank transfer, so the ADMIN can find the money.
    @Column(nullable = false, length = 100)
    private String reference;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentStatus status;

    @Column(nullable = false)
    private Instant submittedAt;

    // The id of the ADMIN. Both fields are empty while the payment is SUBMITTED.
    private Long decidedBy;

    private Instant decidedAt;

    // Stops a confirm and a reject of the same payment at the same moment.
    @Version
    private long version;

    // JPA needs an empty constructor to build objects from table rows.
    protected Payment() {
    }

    // A new payment always starts as SUBMITTED.
    public Payment(Long equbId, int roundNo, Long userId, String username, BigDecimal amount, String reference,
            Instant submittedAt) {
        this.equbId = equbId;
        this.roundNo = roundNo;
        this.userId = userId;
        this.username = username;
        submit(amount, reference, submittedAt);
    }

    // Also used for a REJECTED payment that is sent again. The old decision is removed.
    public void submit(BigDecimal amount, String reference, Instant submittedAt) {
        this.amount = amount;
        this.reference = reference;
        this.submittedAt = submittedAt;
        this.status = PaymentStatus.SUBMITTED;
        this.decidedBy = null;
        this.decidedAt = null;
    }

    public void decide(PaymentStatus decision, Long adminId, Instant decidedAt) {
        this.status = decision;
        this.decidedBy = adminId;
        this.decidedAt = decidedAt;
    }

    public Long getId() {
        return id;
    }

    public Long getEqubId() {
        return equbId;
    }

    public int getRoundNo() {
        return roundNo;
    }

    public Long getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getReference() {
        return reference;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public Long getDecidedBy() {
        return decidedBy;
    }

    public Instant getDecidedAt() {
        return decidedAt;
    }
}
