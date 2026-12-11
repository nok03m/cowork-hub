package com.coworkhub.persistence.repository;

import com.coworkhub.persistence.entity.AdditionalService;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AdditionalServiceRepository extends JpaRepository<AdditionalService, Long> {

    List<AdditionalService> findAllByOrderByNameAsc();

    Optional<AdditionalService> findByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCase(String name);
}
