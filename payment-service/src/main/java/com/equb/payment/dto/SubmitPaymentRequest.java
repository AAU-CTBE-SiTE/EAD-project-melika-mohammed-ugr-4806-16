package com.equb.payment.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

// There is no user and no round here. The user comes from the token and the round from equb-service.
public record SubmitPaymentRequest(
        @Schema(example = "1") @NotNull Long equbId,
        @Schema(example = "1000.00") @NotNull @Positive @Digits(integer = 10, fraction = 2) BigDecimal amount,
        @Schema(example = "TX-1001") @NotBlank @Size(max = 100) String reference) {
}
