package com.coworkhub.business.service.impl;

import com.coworkhub.business.exception.BusinessRuleException;
import com.coworkhub.business.exception.NotFoundException;
import com.coworkhub.business.service.EquipmentService;
import com.coworkhub.persistence.entity.Equipment;
import com.coworkhub.persistence.repository.EquipmentRepository;
import com.coworkhub.persistence.repository.RoomEquipmentRepository;
import com.coworkhub.presentation.dto.NamedRequest;
import com.coworkhub.presentation.dto.NamedResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class EquipmentServiceImpl implements EquipmentService {

    private final EquipmentRepository equipmentRepository;
    private final RoomEquipmentRepository roomEquipmentRepository;

    public EquipmentServiceImpl(EquipmentRepository equipmentRepository,
            RoomEquipmentRepository roomEquipmentRepository) {
        this.equipmentRepository = equipmentRepository;
        this.roomEquipmentRepository = roomEquipmentRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<NamedResponse> list() {
        return equipmentRepository.findAllByOrderByNameAsc().stream().map(NamedResponse::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public NamedResponse getById(Long id) {
        return NamedResponse.from(findOrThrow(id));
    }

    @Override
    @Transactional
    public NamedResponse create(NamedRequest request) {
        ensureNameAvailable(request.name(), null);
        return NamedResponse.from(equipmentRepository.save(new Equipment(request.name())));
    }

    @Override
    @Transactional
    public NamedResponse update(Long id, NamedRequest request) {
        Equipment equipment = findOrThrow(id);
        ensureNameAvailable(request.name(), id);
        equipment.setName(request.name());
        return NamedResponse.from(equipment);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        findOrThrow(id);
        if (roomEquipmentRepository.existsByEquipmentId(id)) {
            throw new BusinessRuleException("RN-12", "Cannot delete equipment used by a room");
        }
        equipmentRepository.deleteById(id);
    }

    private void ensureNameAvailable(String name, Long excludeId) {
        equipmentRepository.findByNameIgnoreCase(name)
                .ifPresent(existing -> {
                    if (excludeId == null || !existing.getId().equals(excludeId)) {
                        throw new BusinessRuleException("RN-11", "Equipment name already exists: " + name);
                    }
                });
    }

    private Equipment findOrThrow(Long id) {
        return equipmentRepository.findById(id).orElseThrow(() -> new NotFoundException("Equipment", id));
    }
}
