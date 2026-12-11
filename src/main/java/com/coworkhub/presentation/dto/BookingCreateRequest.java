package com.coworkhub.presentation.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDateTime;
import java.util.List;

public record BookingCreateRequest(
        @NotNull Long memberId,
        @NotNull Long roomId,
        @NotNull LocalDateTime startTime,
        @NotNull LocalDateTime endTime,
        @NotNull @Positive Integer attendees,
        List<@Valid BookingItemRequest> items) {
}
