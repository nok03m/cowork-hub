package com.coworkhub.business.service.impl;

import com.coworkhub.business.exception.BusinessRuleException;
import com.coworkhub.business.exception.NotFoundException;
import com.coworkhub.business.service.LocationService;
import com.coworkhub.persistence.entity.Location;
import com.coworkhub.persistence.repository.LocationRepository;
import com.coworkhub.persistence.repository.RoomRepository;
import com.coworkhub.presentation.dto.LocationRequest;
import com.coworkhub.presentation.dto.LocationResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class LocationServiceImpl implements LocationService {

    private final LocationRepository locationRepository;
    private final RoomRepository roomRepository;

    public LocationServiceImpl(LocationRepository locationRepository, RoomRepository roomRepository) {
        this.locationRepository = locationRepository;
        this.roomRepository = roomRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<LocationResponse> list() {
        return locationRepository.findAllByOrderByNameAsc().stream().map(LocationResponse::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public LocationResponse getById(Long id) {
        return LocationResponse.from(findOrThrow(id));
    }

    @Override
    @Transactional
    public LocationResponse create(LocationRequest request) {
        Location location = new Location(request.name(), request.city(), request.address(), request.openingTime(),
                request.closingTime());
        return LocationResponse.from(locationRepository.save(location));
    }

    @Override
    @Transactional
    public LocationResponse update(Long id, LocationRequest request) {
        Location location = findOrThrow(id);
        location.setName(request.name());
        location.setCity(request.city());
        location.setAddress(request.address());
        location.setOpeningTime(request.openingTime());
        location.setClosingTime(request.closingTime());
        return LocationResponse.from(location);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        findOrThrow(id);
        if (roomRepository.existsByLocationId(id)) {
            throw new BusinessRuleException("RN-12", "Cannot delete a location with rooms");
        }
        locationRepository.deleteById(id);
    }

    private Location findOrThrow(Long id) {
        return locationRepository.findById(id).orElseThrow(() -> new NotFoundException("Location", id));
    }
}
