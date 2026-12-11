package com.coworkhub.presentation.controller;

import com.coworkhub.business.service.EquipmentService;
import com.coworkhub.presentation.dto.NamedRequest;
import com.coworkhub.presentation.dto.NamedResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/equipamientos")
public class EquipmentController {

    private final EquipmentService equipmentService;

    public EquipmentController(EquipmentService equipmentService) {
        this.equipmentService = equipmentService;
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping
    public List<NamedResponse> list() {
        return equipmentService.list();
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/{id}")
    public NamedResponse getById(@PathVariable Long id) {
        return equipmentService.getById(id);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<NamedResponse> create(@Valid @RequestBody NamedRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(equipmentService.create(request));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    public NamedResponse update(@PathVariable Long id, @Valid @RequestBody NamedRequest request) {
        return equipmentService.update(id, request);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        equipmentService.delete(id);
        return ResponseEntity.ok().build();
    }
}
