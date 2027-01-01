package com.equb.equb.dto;

import com.equb.equb.entity.Equb;
import com.equb.equb.entity.EqubStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;

public record EqubResponse(
        Long id,
        String name,
        BigDecimal contributionAmount,
        int memberLimit,
        int roundDays,
        LocalDate startDate,
        EqubStatus status,
        Long createdBy,
        @Schema(description = "How many members have joined", example = "3") int memberCount,
        @Schema(description = "How many rounds are paid out. The equb has one round per member", example = "1")
        int paidRounds) {

    public static EqubResponse from(Equb equb, int memberCount, int paidRounds) {
        return new EqubResponse(equb.getId(), equb.getName(), equb.getContributionAmount(),
                equb.getMemberLimit(), equb.getRoundDays(), equb.getStartDate(), equb.getStatus(), equb.getCreatedBy(),
                memberCount, paidRounds);
    }
}
