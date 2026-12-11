package com.coworkhub.presentation.dto;

import com.coworkhub.persistence.entity.AdditionalService;

import java.math.BigDecimal;

public record AdditionalServiceResponse(Long id, String name, BigDecimal unitPrice) {

    public static AdditionalServiceResponse from(AdditionalService service) {
        return new AdditionalServiceResponse(service.getId(), service.getName(), service.getUnitPrice());
    }
}
