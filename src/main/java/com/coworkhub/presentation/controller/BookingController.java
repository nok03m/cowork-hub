package com.coworkhub.presentation.controller;

import com.coworkhub.business.service.BookingService;
import com.coworkhub.persistence.entity.BookingStatus;
import com.coworkhub.presentation.dto.BookingCreateRequest;
import com.coworkhub.presentation.dto.BookingItemRequest;
import com.coworkhub.presentation.dto.BookingResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/reservas")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping
    public ResponseEntity<BookingResponse> create(@Valid @RequestBody BookingCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(bookingService.create(request));
    }

    @GetMapping("/{id}")
    public BookingResponse getById(@PathVariable Long id) {
        return bookingService.getById(id);
    }

    @GetMapping
    public List<BookingResponse> list(@RequestParam(required = false) Long miembroId,
            @RequestParam(required = false) Long salaId, @RequestParam(required = false) LocalDate fecha,
            @RequestParam(required = false) BookingStatus estado) {
        return bookingService.list(miembroId, salaId, fecha, estado);
    }

    @PostMapping("/{id}/servicios")
    public BookingResponse addItem(@PathVariable Long id, @Valid @RequestBody BookingItemRequest request) {
        return bookingService.addItem(id, request);
    }

    @DeleteMapping("/{id}/servicios/{servicioId}")
    public BookingResponse removeItem(@PathVariable Long id, @PathVariable Long servicioId) {
        return bookingService.removeItem(id, servicioId);
    }

    @PostMapping("/{id}/confirmar")
    public BookingResponse confirm(@PathVariable Long id) {
        return bookingService.confirm(id);
    }

    @PostMapping("/{id}/cancelar")
    public BookingResponse cancel(@PathVariable Long id) {
        return bookingService.cancel(id);
    }

    @PostMapping("/{id}/completar")
    public BookingResponse complete(@PathVariable Long id) {
        return bookingService.complete(id);
    }
}
