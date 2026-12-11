package com.coworkhub.business.service;

import com.coworkhub.presentation.dto.RoomResponse;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface AvailabilityService {

    List<RoomResponse> findAvailableRooms(Long locationId, LocalDate date, LocalTime startTime, LocalTime endTime,
            Integer minimumCapacity, List<Long> equipmentIds);
}
