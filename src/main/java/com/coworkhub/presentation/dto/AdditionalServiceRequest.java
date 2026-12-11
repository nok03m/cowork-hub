package com.coworkhub.presentation.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record AdditionalServiceRequest(
        @NotBlank String name,
        @NotNull @DecimalMin("0.00") BigDecimal unitPrice) {
}
