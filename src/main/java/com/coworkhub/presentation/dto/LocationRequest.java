package com.coworkhub.presentation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalTime;

public record LocationRequest(
        @NotBlank String name,
        @NotBlank String city,
        @NotBlank String address,
        @NotNull LocalTime openingTime,
        @NotNull LocalTime closingTime) {
}
