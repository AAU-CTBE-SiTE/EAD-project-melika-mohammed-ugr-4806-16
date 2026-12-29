package com.equb.equb.dto;

import com.equb.equb.entity.Equb;
import com.equb.equb.entity.EqubStatus;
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
        Long createdBy) {

    public static EqubResponse from(Equb equb) {
        return new EqubResponse(equb.getId(), equb.getName(), equb.getContributionAmount(),
                equb.getMemberLimit(), equb.getRoundDays(), equb.getStartDate(), equb.getStatus(), equb.getCreatedBy());
    }
}
