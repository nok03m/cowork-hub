package com.coworkhub.presentation.dto;

import com.coworkhub.persistence.entity.Location;

import java.time.LocalTime;

public record LocationResponse(Long id, String name, String city, String address, LocalTime openingTime,
        LocalTime closingTime) {

    public static LocationResponse from(Location location) {
        return new LocationResponse(location.getId(), location.getName(), location.getCity(), location.getAddress(),
                location.getOpeningTime(), location.getClosingTime());
    }
}
