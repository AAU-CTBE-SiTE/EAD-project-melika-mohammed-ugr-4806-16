package com.equb.payment.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

// The user ids are null for a USER, and a null field is left out of the JSON.
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PaymentSummaryResponse(int confirmedCount, List<Long> confirmedUserIds) {
}
