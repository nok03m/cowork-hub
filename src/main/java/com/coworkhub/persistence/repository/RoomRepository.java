package com.coworkhub.persistence.repository;

import com.coworkhub.persistence.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RoomRepository extends JpaRepository<Room, Long> {

    List<Room> findByLocationIdOrderByNameAsc(Long locationId);

    List<Room> findByLocationIdAndActiveTrueOrderByNameAsc(Long locationId);

    Optional<Room> findByLocationIdAndNameIgnoreCase(Long locationId, String name);

    boolean existsByLocationId(Long locationId);

    boolean existsByLocationIdAndNameIgnoreCase(Long locationId, String name);
}
