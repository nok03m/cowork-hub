package com.coworkhub.presentation.controller;

import com.coworkhub.business.service.AdditionalServiceService;
import com.coworkhub.presentation.dto.AdditionalServiceRequest;
import com.coworkhub.presentation.dto.AdditionalServiceResponse;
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
@RequestMapping("/api/servicios-adicionales")
public class AdditionalServiceController {

    private final AdditionalServiceService additionalServiceService;

    public AdditionalServiceController(AdditionalServiceService additionalServiceService) {
        this.additionalServiceService = additionalServiceService;
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping
    public List<AdditionalServiceResponse> list() {
        return additionalServiceService.list();
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/{id}")
    public AdditionalServiceResponse getById(@PathVariable Long id) {
        return additionalServiceService.getById(id);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<AdditionalServiceResponse> create(@Valid @RequestBody AdditionalServiceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(additionalServiceService.create(request));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    public AdditionalServiceResponse update(@PathVariable Long id,
            @Valid @RequestBody AdditionalServiceRequest request) {
        return additionalServiceService.update(id, request);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        additionalServiceService.delete(id);
        return ResponseEntity.ok().build();
    }
}
