package com.equb.equb.dto;

import java.time.LocalDate;

// One equb of the logged-in user, with their own payout turn. Both turn fields are null until the equb starts.
public record MyEqubResponse(EqubResponse equb, Integer payoutTurn, LocalDate payoutDueDate) {
}
