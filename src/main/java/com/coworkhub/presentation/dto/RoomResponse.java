package com.coworkhub.presentation.dto;

import com.coworkhub.persistence.entity.Room;
import com.coworkhub.persistence.entity.RoomType;

import java.math.BigDecimal;
import java.util.List;

public record RoomResponse(Long id, String name, RoomType type, Integer capacity, BigDecimal hourlyRate,
        Boolean active, Long locationId, List<Long> equipmentIds) {

    public static RoomResponse from(Room room) {
        List<Long> equipmentIds = room.getEquipment().stream().map(e -> e.getId()).sorted().toList();
        return new RoomResponse(room.getId(), room.getName(), room.getType(), room.getCapacity(), room.getHourlyRate(),
                room.getActive(), room.getLocation().getId(), equipmentIds);
    }
}
