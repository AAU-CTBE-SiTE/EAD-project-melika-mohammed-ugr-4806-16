package com.equb.payment.client;

import java.math.BigDecimal;

// The answer of equb-service. The two states are text, so a new state there does not break this service.
// Both round fields are null until the equb starts.
public record CurrentRoundResponse(
        String equbStatus,
        Integer roundNo,
        String roundStatus,
        BigDecimal contributionAmount,
        boolean member) {

    public boolean isCollecting() {
        return "ACTIVE".equals(equbStatus) && "COLLECTING".equals(roundStatus);
    }
}
