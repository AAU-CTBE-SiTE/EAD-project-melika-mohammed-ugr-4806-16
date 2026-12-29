package com.equb.equb.service;

import com.equb.equb.entity.Membership;
import java.util.List;

// Puts the members in payout order. It is an interface, so a test can use a fixed order.
@FunctionalInterface
public interface MemberShuffler {

    void shuffle(List<Membership> members);
}
