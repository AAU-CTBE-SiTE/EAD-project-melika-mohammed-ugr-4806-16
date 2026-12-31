package com.equb.equb.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

// The highest memberLimit is not here, because it is a setting that can change. EqubService checks it.
public record CreateEqubRequest(
        @Schema(example = "Family equb") @NotBlank @Size(max = 100) String name,
        @Schema(example = "1000.00") @NotNull @Positive @Digits(integer = 10, fraction = 2) BigDecimal contributionAmount,
        @Schema(example = "5") @NotNull @Min(2) Integer memberLimit,
        @Schema(example = "30") @NotNull @Min(1) @Max(365) Integer roundDays) {
}
