package com.coworkhub.persistence.repository;

import com.coworkhub.persistence.entity.Booking;
import com.coworkhub.persistence.entity.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByMemberIdOrderByStartTimeAsc(Long memberId);

    List<Booking> findByMemberIdAndStatusInOrderByStartTimeAsc(Long memberId, Collection<BookingStatus> statuses);

    List<Booking> findByStatusOrderByStartTimeAsc(BookingStatus status);

    List<Booking> findByRoomIdAndStartTimeBetweenOrderByStartTimeAsc(Long roomId, LocalDateTime from,
            LocalDateTime to);

    /** Overlap check for RN-01: an existing booking overlaps when it starts before the new one ends and ends after the new one starts. */
    List<Booking> findByRoomIdAndStatusInAndStartTimeLessThanAndEndTimeGreaterThan(Long roomId,
            Collection<BookingStatus> statuses, LocalDateTime endTime, LocalDateTime startTime);

    long countByMemberIdAndStatusInAndStartTimeAfter(Long memberId, Collection<BookingStatus> statuses,
            LocalDateTime startTime);

    List<Booking> findByMemberIdAndStartTimeGreaterThanEqualAndStartTimeLessThanOrderByStartTimeAsc(Long memberId,
            LocalDateTime from, LocalDateTime to);

    boolean existsByRoomId(Long roomId);

    boolean existsByMemberId(Long memberId);
}
