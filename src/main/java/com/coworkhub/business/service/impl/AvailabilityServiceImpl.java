package com.coworkhub.business.service.impl;

import com.coworkhub.business.exception.BadRequestException;
import com.coworkhub.business.exception.NotFoundException;
import com.coworkhub.business.service.AvailabilityService;
import com.coworkhub.persistence.entity.Booking;
import com.coworkhub.persistence.entity.BookingStatus;
import com.coworkhub.persistence.entity.Room;
import com.coworkhub.persistence.repository.BookingRepository;
import com.coworkhub.persistence.repository.LocationRepository;
import com.coworkhub.persistence.repository.RoomRepository;
import com.coworkhub.presentation.dto.RoomResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class AvailabilityServiceImpl implements AvailabilityService {

    private static final List<BookingStatus> ACTIVE_STATUSES = List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED);

    private final RoomRepository roomRepository;
    private final LocationRepository locationRepository;
    private final BookingRepository bookingRepository;

    public AvailabilityServiceImpl(RoomRepository roomRepository, LocationRepository locationRepository,
            BookingRepository bookingRepository) {
        this.roomRepository = roomRepository;
        this.locationRepository = locationRepository;
        this.bookingRepository = bookingRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<RoomResponse> findAvailableRooms(Long locationId, LocalDate date, LocalTime startTime, LocalTime endTime,
            Integer minimumCapacity, List<Long> equipmentIds) {
        locationRepository.findById(locationId).orElseThrow(() -> new NotFoundException("Location", locationId));
        if (!endTime.isAfter(startTime)) {
            throw new BadRequestException("horaFin must be after horaInicio");
        }
        LocalDateTime start = date.atTime(startTime);
        LocalDateTime end = date.atTime(endTime);

        List<Room> candidates = roomRepository.findByLocationIdAndActiveTrueOrderByNameAsc(locationId).stream()
                .filter(room -> minimumCapacity == null || room.getCapacity() >= minimumCapacity)
                .filter(room -> equipmentIds == null || equipmentIds.isEmpty()
                        || new HashSet<>(room.getEquipment().stream().map(e -> e.getId()).toList())
                                .containsAll(equipmentIds))
                .toList();
        if (candidates.isEmpty()) {
            return List.of();
        }
        List<Long> roomIds = candidates.stream().map(Room::getId).toList();
        Set<Long> busyRoomIds = new HashSet<>();
        for (Booking booking : bookingRepository.findOverlappingBookings(roomIds, ACTIVE_STATUSES, start, end)) {
            busyRoomIds.add(booking.getRoom().getId());
        }
        return candidates.stream().filter(room -> !busyRoomIds.contains(room.getId())).map(RoomResponse::from).toList();
    }
}
