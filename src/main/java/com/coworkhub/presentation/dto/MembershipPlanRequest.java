package com.coworkhub.presentation.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

public record MembershipPlanRequest(
        @NotBlank String name,
        @NotNull @PositiveOrZero Integer includedHoursPerMonth,
        @NotNull @DecimalMin("0.00") @DecimalMax("100.00") BigDecimal overageDiscount,
        @NotNull @PositiveOrZero Integer maxActiveBookings) {
}
