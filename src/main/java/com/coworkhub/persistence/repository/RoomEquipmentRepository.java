package com.coworkhub.persistence.repository;

import com.coworkhub.persistence.entity.RoomEquipment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RoomEquipmentRepository extends JpaRepository<RoomEquipment, Long> {

    List<RoomEquipment> findByRoomId(Long roomId);

    boolean existsByRoomIdAndEquipmentId(Long roomId, Long equipmentId);

    boolean existsByEquipmentId(Long equipmentId);
}
