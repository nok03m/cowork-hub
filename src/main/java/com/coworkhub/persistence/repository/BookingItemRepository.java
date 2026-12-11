package com.coworkhub.persistence.repository;

import com.coworkhub.persistence.entity.BookingItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BookingItemRepository extends JpaRepository<BookingItem, Long> {

    List<BookingItem> findByBookingId(Long bookingId);

    boolean existsByAdditionalServiceId(Long additionalServiceId);
}
