package com.coworkhub.presentation.dto;

import com.coworkhub.persistence.entity.Equipment;

public record NamedResponse(Long id, String name) {

    public static NamedResponse from(Equipment equipment) {
        return new NamedResponse(equipment.getId(), equipment.getName());
    }
}
