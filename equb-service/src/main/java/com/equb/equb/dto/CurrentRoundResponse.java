package com.equb.equb.dto;

import com.equb.equb.entity.EqubStatus;
import com.equb.equb.entity.RoundStatus;
import java.math.BigDecimal;

// What payment-service needs to check a payment. Both round fields are null until the equb starts.
// "member" says if the caller, the user in the token, is in this equb.
public record CurrentRoundResponse(
        EqubStatus equbStatus,
        Integer roundNo,
        RoundStatus roundStatus,
        BigDecimal contributionAmount,
        boolean member) {
}
