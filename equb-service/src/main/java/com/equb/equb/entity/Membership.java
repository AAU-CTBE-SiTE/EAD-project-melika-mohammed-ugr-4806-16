package com.equb.equb.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

// One user in one equb. The database also refuses the same user or the same turn twice in one equb.
@Entity
@Table(name = "memberships", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"equb_id", "user_id"}),
        @UniqueConstraint(columnNames = {"equb_id", "payout_order"})
})
public class Membership {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // LAZY: reading a membership does not also read its equb until it is needed.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "equb_id", nullable = false)
    private Equb equb;

    // The id and the name come from the token, because the users table is in another database.
    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false, length = 50)
    private String username;

    // The round in which this member receives the pot. Empty until the equb starts.
    @Column(name = "payout_order")
    private Integer payoutOrder;

    // JPA needs an empty constructor to build objects from table rows.
    protected Membership() {
    }

    public Membership(Equb equb, Long userId, String username) {
        this.equb = equb;
        this.userId = userId;
        this.username = username;
    }

    public Long getId() {
        return id;
    }

    public Equb getEqub() {
        return equb;
    }

    public Long getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public Integer getPayoutOrder() {
        return payoutOrder;
    }

    public void setPayoutOrder(Integer payoutOrder) {
        this.payoutOrder = payoutOrder;
    }
}
