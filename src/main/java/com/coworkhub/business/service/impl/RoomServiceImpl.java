package com.coworkhub.business.service.impl;

import com.coworkhub.business.exception.BusinessRuleException;
import com.coworkhub.business.exception.NotFoundException;
import com.coworkhub.business.service.RoomService;
import com.coworkhub.persistence.entity.Equipment;
import com.coworkhub.persistence.entity.Location;
import com.coworkhub.persistence.entity.Room;
import com.coworkhub.persistence.entity.RoomEquipment;
import com.coworkhub.persistence.repository.BookingRepository;
import com.coworkhub.persistence.repository.EquipmentRepository;
import com.coworkhub.persistence.repository.LocationRepository;
import com.coworkhub.persistence.repository.RoomRepository;
import com.coworkhub.presentation.dto.RoomRequest;
import com.coworkhub.presentation.dto.RoomResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;

@Service
public class RoomServiceImpl implements RoomService {

    private final RoomRepository roomRepository;
    private final LocationRepository locationRepository;
    private final EquipmentRepository equipmentRepository;
    private final BookingRepository bookingRepository;

    public RoomServiceImpl(RoomRepository roomRepository, LocationRepository locationRepository,
            EquipmentRepository equipmentRepository, BookingRepository bookingRepository) {
        this.roomRepository = roomRepository;
        this.locationRepository = locationRepository;
        this.equipmentRepository = equipmentRepository;
        this.bookingRepository = bookingRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<RoomResponse> list(Long locationId) {
        List<Room> rooms = locationId == null ? roomRepository.findAll()
                : roomRepository.findByLocationIdOrderByNameAsc(locationId);
        return rooms.stream().map(RoomResponse::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public RoomResponse getById(Long id) {
        return RoomResponse.from(findOrThrow(id));
    }

    @Override
    @Transactional
    public RoomResponse create(RoomRequest request) {
        Location location = findLocationOrThrow(request.locationId());
        List<Equipment> equipment = findEquipment(request.equipmentIds());
        ensureNameAvailable(location.getId(), request.name(), null);
        Room room = new Room(request.name(), request.type(), request.capacity(), request.hourlyRate(), request.active(),
                location);
        equipment.forEach(eq -> room.getRoomEquipment().add(new RoomEquipment(room, eq)));
        return RoomResponse.from(roomRepository.save(room));
    }

    @Override
    @Transactional
    public RoomResponse update(Long id, RoomRequest request) {
        Room room = findOrThrow(id);
        Location location = findLocationOrThrow(request.locationId());
        List<Equipment> equipment = findEquipment(request.equipmentIds());
        ensureNameAvailable(location.getId(), request.name(), id);
        room.setName(request.name());
        room.setType(request.type());
        room.setCapacity(request.capacity());
        room.setHourlyRate(request.hourlyRate());
        room.setActive(request.active());
        room.setLocation(location);
        room.getRoomEquipment().clear();
        equipment.forEach(eq -> room.getRoomEquipment().add(new RoomEquipment(room, eq)));
        return RoomResponse.from(room);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        findOrThrow(id);
        if (bookingRepository.existsByRoomId(id)) {
            throw new BusinessRuleException("RN-12", "Cannot delete a room with bookings");
        }
        roomRepository.deleteById(id);
    }

    private void ensureNameAvailable(Long locationId, String name, Long excludeRoomId) {
        roomRepository.findByLocationIdAndNameIgnoreCase(locationId, name)
                .ifPresent(existing -> {
                    if (excludeRoomId == null || !existing.getId().equals(excludeRoomId)) {
                        throw new BusinessRuleException("RN-11",
                                "Room name already exists in this location: " + name);
                    }
                });
    }

    private List<Equipment> findEquipment(List<Long> equipmentIds) {
        if (equipmentIds == null || equipmentIds.isEmpty()) {
            return List.of();
        }
        return new LinkedHashSet<>(equipmentIds).stream()
                .map(eqId -> equipmentRepository.findById(eqId)
                        .orElseThrow(() -> new NotFoundException("Equipment", eqId)))
                .toList();
    }

    private Location findLocationOrThrow(Long id) {
        return locationRepository.findById(id).orElseThrow(() -> new NotFoundException("Location", id));
    }

    private Room findOrThrow(Long id) {
        return roomRepository.findById(id).orElseThrow(() -> new NotFoundException("Room", id));
    }
}
