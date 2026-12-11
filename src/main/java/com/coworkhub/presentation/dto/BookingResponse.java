package com.coworkhub.presentation.dto;

import com.coworkhub.persistence.entity.Booking;
import com.coworkhub.persistence.entity.BookingStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record BookingResponse(Long id, Long memberId, Long roomId, LocalDateTime startTime, LocalDateTime endTime,
        Integer attendees, BookingStatus status, BigDecimal roomCost, BigDecimal servicesCost, BigDecimal totalCost,
        BigDecimal cancellationFee, List<BookingItemResponse> items) {

    public static BookingResponse from(Booking booking) {
        List<BookingItemResponse> items = booking.getItems().stream().map(BookingItemResponse::from).toList();
        return new BookingResponse(booking.getId(), booking.getMember().getId(), booking.getRoom().getId(),
                booking.getStartTime(), booking.getEndTime(), booking.getAttendees(), booking.getStatus(),
                booking.getRoomCost(), booking.getServicesCost(), booking.getTotalCost(), booking.getCancellationFee(),
                items);
    }
}
