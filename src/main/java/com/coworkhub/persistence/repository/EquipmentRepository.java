package com.coworkhub.persistence.repository;

import com.coworkhub.persistence.entity.Equipment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EquipmentRepository extends JpaRepository<Equipment, Long> {

    List<Equipment> findAllByOrderByNameAsc();

    Optional<Equipment> findByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCase(String name);
}
