package com.coworkhub.business.service;

import com.coworkhub.persistence.entity.BookingStatus;
import com.coworkhub.presentation.dto.BookingCreateRequest;
import com.coworkhub.presentation.dto.BookingItemRequest;
import com.coworkhub.presentation.dto.BookingResponse;

import java.time.LocalDate;
import java.util.List;

public interface BookingService {

    BookingResponse create(BookingCreateRequest request);

    BookingResponse getById(Long id);

    List<BookingResponse> list(Long memberId, Long roomId, LocalDate date, BookingStatus status);

    BookingResponse addItem(Long bookingId, BookingItemRequest request);

    BookingResponse removeItem(Long bookingId, Long serviceId);

    BookingResponse confirm(Long id);

    BookingResponse cancel(Long id);

    BookingResponse complete(Long id);
}
