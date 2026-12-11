package com.coworkhub.presentation.dto;

import java.math.BigDecimal;

public record ConsumptionResponse(Long memberId, String month, BigDecimal includedHours, BigDecimal usedHours,
        BigDecimal remainingHours, BigDecimal overageHours) {
}
