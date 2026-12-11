package com.coworkhub.business.service.impl;

import com.coworkhub.business.exception.BusinessRuleException;
import com.coworkhub.business.exception.NotFoundException;
import com.coworkhub.business.security.SecurityUtils;
import com.coworkhub.business.service.BookingService;
import com.coworkhub.persistence.entity.AdditionalService;
import com.coworkhub.persistence.entity.Booking;
import com.coworkhub.persistence.entity.BookingItem;
import com.coworkhub.persistence.entity.BookingStatus;
import com.coworkhub.persistence.entity.Member;
import com.coworkhub.persistence.entity.MemberStatus;
import com.coworkhub.persistence.entity.Room;
import com.coworkhub.persistence.repository.AdditionalServiceRepository;
import com.coworkhub.persistence.repository.BookingRepository;
import com.coworkhub.persistence.repository.MemberRepository;
import com.coworkhub.persistence.repository.RoomRepository;
import com.coworkhub.presentation.dto.BookingCreateRequest;
import com.coworkhub.presentation.dto.BookingItemRequest;
import com.coworkhub.presentation.dto.BookingResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class BookingServiceImpl implements BookingService {

    private static final List<BookingStatus> ACTIVE_STATUSES = List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED);
    private static final List<BookingStatus> CONSUMING_STATUSES = List.of(BookingStatus.PENDING,
            BookingStatus.CONFIRMED, BookingStatus.COMPLETED);

    private final BookingRepository bookingRepository;
    private final RoomRepository roomRepository;
    private final MemberRepository memberRepository;
    private final AdditionalServiceRepository additionalServiceRepository;
    private final Clock clock;

    public BookingServiceImpl(BookingRepository bookingRepository, RoomRepository roomRepository,
            MemberRepository memberRepository, AdditionalServiceRepository additionalServiceRepository, Clock clock) {
        this.bookingRepository = bookingRepository;
        this.roomRepository = roomRepository;
        this.memberRepository = memberRepository;
        this.additionalServiceRepository = additionalServiceRepository;
        this.clock = clock;
    }

    @Override
    @Transactional
    public BookingResponse create(BookingCreateRequest request) {
        SecurityUtils.requireOwnMemberData(request.memberId());
        LocalDateTime now = LocalDateTime.now(clock);
        // Locking the room row serializes concurrent creations for the same room (RN-01).
        Room room = roomRepository.findByIdForUpdate(request.roomId())
                .orElseThrow(() -> new NotFoundException("Room", request.roomId()));
        Member member = memberRepository.findById(request.memberId())
                .orElseThrow(() -> new NotFoundException("Member", request.memberId()));

        validateDuration(request.startTime(), request.endTime());
        validateSchedule(request, room, now);

        if (!Boolean.TRUE.equals(room.getActive()) || request.attendees() > room.getCapacity()) {
            throw new BusinessRuleException("RN-04", "Room is inactive or attendees exceed its capacity");
        }
        if (member.getStatus() != MemberStatus.ACTIVE) {
            throw new BusinessRuleException("RN-05", "Only an ACTIVE member can book");
        }
        long activeFuture = bookingRepository.countByMemberIdAndStatusInAndStartTimeAfter(member.getId(),
                ACTIVE_STATUSES, now);
        if (activeFuture >= member.getMembershipPlan().getMaxActiveBookings()) {
            throw new BusinessRuleException("RN-06", "Member already has the maximum active bookings of their plan");
        }
        boolean overlaps = !bookingRepository.findByRoomIdAndStatusInAndStartTimeLessThanAndEndTimeGreaterThan(
                room.getId(), ACTIVE_STATUSES, request.endTime(), request.startTime()).isEmpty();
        if (overlaps) {
            throw new BusinessRuleException("RN-01", "The room is already booked in that schedule");
        }

        Map<Long, Integer> quantities = mergeQuantities(request.items());
        Map<Long, AdditionalService> services = loadServices(quantities.keySet());

        BigDecimal roomCost = calculateRoomCost(member, room, request.startTime(), request.endTime());
        Booking booking = new Booking(request.startTime(), request.endTime(), request.attendees(), BookingStatus.PENDING,
                roomCost, BigDecimal.ZERO, roomCost, BigDecimal.ZERO, room, member);
        quantities.forEach((serviceId, quantity) -> booking.getItems()
                .add(new BookingItem(quantity, services.get(serviceId).getUnitPrice(), booking, services.get(serviceId))));
        recalculateServices(booking);
        return BookingResponse.from(bookingRepository.save(booking));
    }

    @Override
    @Transactional(readOnly = true)
    public BookingResponse getById(Long id) {
        Booking booking = findOrThrow(id);
        SecurityUtils.requireOwnMemberData(booking.getMember().getId());
        return BookingResponse.from(booking);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingResponse> list(Long memberId, Long roomId, LocalDate date, BookingStatus status) {
        SecurityUtils.requireOwnMemberData(memberId);
        List<Booking> bookings;
        if (status != null) {
            bookings = bookingRepository.findByStatusOrderByStartTimeAsc(status);
        } else if (memberId != null) {
            bookings = bookingRepository.findByMemberIdOrderByStartTimeAsc(memberId);
        } else if (roomId != null && date != null) {
            bookings = bookingRepository.findByRoomIdAndStartTimeGreaterThanEqualAndStartTimeLessThanOrderByStartTimeAsc(
                    roomId, date.atStartOfDay(), date.plusDays(1).atStartOfDay());
        } else {
            bookings = bookingRepository.findAll();
        }
        return bookings.stream().map(BookingResponse::from).toList();
    }

    @Override
    @Transactional
    public BookingResponse addItem(Long bookingId, BookingItemRequest request) {
        Booking booking = findOrThrow(bookingId);
        SecurityUtils.requireOwnMemberData(booking.getMember().getId());
        ensurePending(booking);
        AdditionalService service = additionalServiceRepository.findById(request.serviceId())
                .orElseThrow(() -> new NotFoundException("AdditionalService", request.serviceId()));
        booking.getItems().stream().filter(i -> i.getAdditionalService().getId().equals(service.getId()))
                .findFirst()
                .ifPresentOrElse(item -> item.setQuantity(item.getQuantity() + request.quantity()),
                        () -> booking.getItems()
                                .add(new BookingItem(request.quantity(), service.getUnitPrice(), booking, service)));
        recalculateServices(booking);
        return BookingResponse.from(booking);
    }

    @Override
    @Transactional
    public BookingResponse removeItem(Long bookingId, Long serviceId) {
        Booking booking = findOrThrow(bookingId);
        SecurityUtils.requireOwnMemberData(booking.getMember().getId());
        ensurePending(booking);
        BookingItem item = booking.getItems().stream()
                .filter(i -> i.getAdditionalService().getId().equals(serviceId)).findFirst()
                .orElseThrow(() -> new NotFoundException("BookingItem", serviceId));
        booking.getItems().remove(item);
        recalculateServices(booking);
        return BookingResponse.from(booking);
    }

    @Override
    @Transactional
    public BookingResponse confirm(Long id) {
        Booking booking = findOrThrow(id);
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new BusinessRuleException("RN-09", "Only a PENDING booking can be confirmed");
        }
        booking.setStatus(BookingStatus.CONFIRMED);
        return BookingResponse.from(booking);
    }

    @Override
    @Transactional
    public BookingResponse cancel(Long id) {
        Booking booking = findOrThrow(id);
        SecurityUtils.requireOwnMemberData(booking.getMember().getId());
        if (booking.getStatus() != BookingStatus.PENDING && booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new BusinessRuleException("RN-09", "Only a PENDING or CONFIRMED booking can be cancelled");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        long minutesUntilStart = Duration.between(now, booking.getStartTime()).toMinutes();
        if (minutesUntilStart < 120) {
            throw new BusinessRuleException("RN-08",
                    "A booking cannot be cancelled with less than 2 hours notice or after it has started");
        }
        BigDecimal fee = minutesUntilStart >= 24 * 60 ? BigDecimal.ZERO
                : booking.getRoomCost().multiply(new BigDecimal("0.50")).setScale(2, RoundingMode.HALF_UP);
        booking.setCancellationFee(fee);
        booking.setStatus(BookingStatus.CANCELLED);
        return BookingResponse.from(booking);
    }

    @Override
    @Transactional
    public BookingResponse complete(Long id) {
        Booking booking = findOrThrow(id);
        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new BusinessRuleException("RN-09", "Only a CONFIRMED booking can be completed");
        }
        booking.setStatus(BookingStatus.COMPLETED);
        return BookingResponse.from(booking);
    }

    private void validateDuration(LocalDateTime start, LocalDateTime end) {
        long minutes = Duration.between(start, end).toMinutes();
        if (!start.toLocalDate().equals(end.toLocalDate()) || minutes < 30 || minutes > 8 * 60 || minutes % 30 != 0) {
            throw new BusinessRuleException("RN-02",
                    "A booking must last between 30 minutes and 8 hours, in 30-minute multiples, within the same day");
        }
    }

    private void validateSchedule(BookingCreateRequest request, Room room, LocalDateTime now) {
        if (request.startTime().isBefore(now.plusHours(1))) {
            throw new BusinessRuleException("RN-03",
                    "A booking must be in the future and made at least 1 hour in advance");
        }
        LocalDateTime opening = request.startTime().toLocalDate().atTime(room.getLocation().getOpeningTime());
        LocalDateTime closing = request.startTime().toLocalDate().atTime(room.getLocation().getClosingTime());
        if (request.startTime().isBefore(opening) || request.endTime().isAfter(closing)) {
            throw new BusinessRuleException("RN-03", "A booking must fall within the location opening hours");
        }
    }

    private BigDecimal calculateRoomCost(Member member, Room room, LocalDateTime start, LocalDateTime end) {
        YearMonth month = YearMonth.from(start);
        long usedBeforeMinutes = bookingRepository
                .findByMemberIdAndStartTimeGreaterThanEqualAndStartTimeLessThanOrderByStartTimeAsc(member.getId(),
                        month.atDay(1).atStartOfDay(), month.plusMonths(1).atDay(1).atStartOfDay())
                .stream().filter(b -> CONSUMING_STATUSES.contains(b.getStatus()))
                .mapToLong(b -> Duration.between(b.getStartTime(), b.getEndTime()).toMinutes()).sum();
        long includedMinutes = (long) member.getMembershipPlan().getIncludedHoursPerMonth() * 60;
        long durationMinutes = Duration.between(start, end).toMinutes();
        long freeMinutes = Math.min(durationMinutes, Math.max(0, includedMinutes - usedBeforeMinutes));
        long billableMinutes = durationMinutes - freeMinutes;
        BigDecimal discountFactor = BigDecimal.ONE
                .subtract(member.getMembershipPlan().getOverageDiscount().movePointLeft(2));
        return room.getHourlyRate().multiply(BigDecimal.valueOf(billableMinutes)).divide(BigDecimal.valueOf(60), 10,
                RoundingMode.HALF_UP).multiply(discountFactor).setScale(2, RoundingMode.HALF_UP);
    }

    private Map<Long, Integer> mergeQuantities(List<BookingItemRequest> items) {
        Map<Long, Integer> quantities = new LinkedHashMap<>();
        if (items != null) {
            items.forEach(item -> quantities.merge(item.serviceId(), item.quantity(), Integer::sum));
        }
        return quantities;
    }

    private Map<Long, AdditionalService> loadServices(Iterable<Long> serviceIds) {
        Map<Long, AdditionalService> services = new LinkedHashMap<>();
        for (Long serviceId : serviceIds) {
            services.put(serviceId, additionalServiceRepository.findById(serviceId)
                    .orElseThrow(() -> new NotFoundException("AdditionalService", serviceId)));
        }
        return services;
    }

    private void ensurePending(Booking booking) {
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new BusinessRuleException("RN-10", "Booking items can only be changed while the booking is PENDING");
        }
    }

    private void recalculateServices(Booking booking) {
        BigDecimal servicesCost = booking.getItems().stream()
                .map(item -> item.getAppliedUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);
        booking.setServicesCost(servicesCost);
        booking.setTotalCost(booking.getRoomCost().add(servicesCost).setScale(2, RoundingMode.HALF_UP));
    }

    private Booking findOrThrow(Long id) {
        return bookingRepository.findById(id).orElseThrow(() -> new NotFoundException("Booking", id));
    }
}
