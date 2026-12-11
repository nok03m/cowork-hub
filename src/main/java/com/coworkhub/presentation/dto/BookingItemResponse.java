package com.coworkhub.presentation.dto;

import com.coworkhub.persistence.entity.BookingItem;

import java.math.BigDecimal;

public record BookingItemResponse(Long id, Long serviceId, String serviceName, Integer quantity,
        BigDecimal appliedUnitPrice) {

    public static BookingItemResponse from(BookingItem item) {
        return new BookingItemResponse(item.getId(), item.getAdditionalService().getId(),
                item.getAdditionalService().getName(), item.getQuantity(), item.getAppliedUnitPrice());
    }
}
