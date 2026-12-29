package com.equb.equb.dto;

import com.equb.equb.entity.Round;
import com.equb.equb.entity.RoundStatus;
import java.time.Instant;
import java.time.LocalDate;

public record RoundResponse(
        int roundNo,
        MemberResponse recipient,
        RoundStatus status,
        LocalDate dueDate,
        Instant paidOutAt) {

    public static RoundResponse from(Round round) {
        return new RoundResponse(round.getRoundNo(), MemberResponse.from(round.getRecipient()),
                round.getStatus(), round.getDueDate(), round.getPaidOutAt());
    }
}
