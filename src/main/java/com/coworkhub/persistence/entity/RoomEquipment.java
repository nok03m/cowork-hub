package com.coworkhub.persistence.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * Intermediate entity for the Room &lt;-&gt; Equipment N-to-N relationship.
 * An explicit entity (instead of an implicit join table) guarantees a primary
 * key on room_equipment, which Aiven MySQL requires.
 */
@Entity
@Table(name = "room_equipment", uniqueConstraints = @UniqueConstraint(name = "uk_room_equipment", columnNames = {
        "room_id", "equipment_id" }))
public class RoomEquipment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "equipment_id", nullable = false)
    private Equipment equipment;

    protected RoomEquipment() {
    }

    public RoomEquipment(Room room, Equipment equipment) {
        this.room = room;
        this.equipment = equipment;
    }

    public Long getId() {
        return id;
    }

    public Room getRoom() {
        return room;
    }

    public void setRoom(Room room) {
        this.room = room;
    }

    public Equipment getEquipment() {
        return equipment;
    }

    public void setEquipment(Equipment equipment) {
        this.equipment = equipment;
    }

    public Long getRoomId() {
        return room == null ? null : room.getId();
    }

    public Long getEquipmentId() {
        return equipment == null ? null : equipment.getId();
    }
}
