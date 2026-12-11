package com.coworkhub.business.service.impl;

import com.coworkhub.business.exception.BusinessRuleException;
import com.coworkhub.business.exception.NotFoundException;
import com.coworkhub.business.service.AdditionalServiceService;
import com.coworkhub.persistence.entity.AdditionalService;
import com.coworkhub.persistence.repository.AdditionalServiceRepository;
import com.coworkhub.persistence.repository.BookingItemRepository;
import com.coworkhub.presentation.dto.AdditionalServiceRequest;
import com.coworkhub.presentation.dto.AdditionalServiceResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AdditionalServiceServiceImpl implements AdditionalServiceService {

    private final AdditionalServiceRepository serviceRepository;
    private final BookingItemRepository bookingItemRepository;

    public AdditionalServiceServiceImpl(AdditionalServiceRepository serviceRepository,
            BookingItemRepository bookingItemRepository) {
        this.serviceRepository = serviceRepository;
        this.bookingItemRepository = bookingItemRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AdditionalServiceResponse> list() {
        return serviceRepository.findAllByOrderByNameAsc().stream().map(AdditionalServiceResponse::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AdditionalServiceResponse getById(Long id) {
        return AdditionalServiceResponse.from(findOrThrow(id));
    }

    @Override
    @Transactional
    public AdditionalServiceResponse create(AdditionalServiceRequest request) {
        ensureNameAvailable(request.name(), null);
        AdditionalService service = new AdditionalService(request.name(), request.unitPrice());
        return AdditionalServiceResponse.from(serviceRepository.save(service));
    }

    @Override
    @Transactional
    public AdditionalServiceResponse update(Long id, AdditionalServiceRequest request) {
        AdditionalService service = findOrThrow(id);
        ensureNameAvailable(request.name(), id);
        service.setName(request.name());
        service.setUnitPrice(request.unitPrice());
        return AdditionalServiceResponse.from(service);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        findOrThrow(id);
        if (bookingItemRepository.existsByAdditionalServiceId(id)) {
            throw new BusinessRuleException("RN-12", "Cannot delete a service used in a booking");
        }
        serviceRepository.deleteById(id);
    }

    private void ensureNameAvailable(String name, Long excludeId) {
        serviceRepository.findByNameIgnoreCase(name)
                .ifPresent(existing -> {
                    if (excludeId == null || !existing.getId().equals(excludeId)) {
                        throw new BusinessRuleException("RN-11", "Additional service name already exists: " + name);
                    }
                });
    }

    private AdditionalService findOrThrow(Long id) {
        return serviceRepository.findById(id).orElseThrow(() -> new NotFoundException("AdditionalService", id));
    }
}
