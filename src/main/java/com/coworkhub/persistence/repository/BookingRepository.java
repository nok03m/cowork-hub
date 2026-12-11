package com.coworkhub.persistence.repository;

import com.coworkhub.persistence.entity.Booking;
import com.coworkhub.persistence.entity.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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

    List<Booking> findByRoomIdAndStartTimeGreaterThanEqualAndStartTimeLessThanOrderByStartTimeAsc(Long roomId,
            LocalDateTime from, LocalDateTime to);

    /** All bookings (of the given rooms) that overlap [start, end). Used by availability. */
    @Query("select b from Booking b where b.room.id in :roomIds and b.status in :statuses "
            + "and b.startTime < :end and b.endTime > :start")
    List<Booking> findOverlappingBookings(@Param("roomIds") Collection<Long> roomIds,
            @Param("statuses") Collection<BookingStatus> statuses, @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    boolean existsByRoomId(Long roomId);

    boolean existsByMemberId(Long memberId);
}
