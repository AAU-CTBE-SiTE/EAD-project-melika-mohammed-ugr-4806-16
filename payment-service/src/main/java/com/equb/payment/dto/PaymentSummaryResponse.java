package com.equb.payment.dto;

import com.equb.payment.entity.PaymentStatus;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

// A null field is left out of the JSON. Only an ADMIN gets the user ids.
// Only a USER gets ownStatus, the status of their own payment. It is null when they have not paid yet.
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PaymentSummaryResponse(int confirmedCount, List<Long> confirmedUserIds, PaymentStatus ownStatus) {
}
