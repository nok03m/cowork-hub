package com.coworkhub.presentation.dto;

import com.coworkhub.persistence.entity.RoomType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.List;

public record RoomRequest(
        @NotBlank String name,
        @NotNull RoomType type,
        @NotNull @Positive Integer capacity,
        @NotNull @DecimalMin("0.00") BigDecimal hourlyRate,
        @NotNull Boolean active,
        @NotNull Long locationId,
        List<Long> equipmentIds) {
}
