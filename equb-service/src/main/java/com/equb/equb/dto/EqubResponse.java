package com.equb.equb.dto;

import com.equb.equb.entity.Equb;
import com.equb.equb.entity.EqubStatus;
import java.math.BigDecimal;

public record EqubResponse(
        Long id,
        String name,
        BigDecimal contributionAmount,
        int memberLimit,
        int roundDays,
        EqubStatus status,
        Long createdBy) {

    public static EqubResponse from(Equb equb) {
        return new EqubResponse(equb.getId(), equb.getName(), equb.getContributionAmount(),
                equb.getMemberLimit(), equb.getRoundDays(), equb.getStatus(), equb.getCreatedBy());
    }
}
