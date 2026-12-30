package com.equb.equb.dto;

import com.equb.equb.entity.RoundStatus;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

// A null field is left out of the JSON. Only an ADMIN gets "members", and only a member gets "ownStatus".
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CurrentRoundStatusResponse(
        int roundNo,
        RoundStatus roundStatus,
        int paidCount,
        int memberCount,
        String ownStatus,
        List<MemberPaymentResponse> members) {
}
