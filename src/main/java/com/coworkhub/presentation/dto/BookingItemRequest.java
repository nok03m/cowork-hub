package com.coworkhub.presentation.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record BookingItemRequest(@NotNull Long serviceId, @NotNull @Positive Integer quantity) {
}
