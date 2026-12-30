package com.equb.equb.client;

import java.util.List;

// The answer of payment-service. For a USER the ids are null. For an ADMIN ownStatus is null.
// ownStatus is text, so a new status there does not break this service.
public record PaymentSummaryResponse(int confirmedCount, List<Long> confirmedUserIds, String ownStatus) {
}
