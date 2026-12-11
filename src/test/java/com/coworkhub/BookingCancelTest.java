package com.coworkhub;

import com.coworkhub.business.exception.BusinessRuleException;
import com.coworkhub.business.service.BookingService;
import com.coworkhub.business.service.impl.BookingServiceImpl;
import com.coworkhub.persistence.entity.Booking;
import com.coworkhub.persistence.entity.BookingStatus;
import com.coworkhub.persistence.entity.Location;
import com.coworkhub.persistence.entity.Member;
import com.coworkhub.persistence.entity.MemberStatus;
import com.coworkhub.persistence.entity.MembershipPlan;
import com.coworkhub.persistence.entity.Room;
import com.coworkhub.persistence.entity.RoomType;
import com.coworkhub.persistence.repository.AdditionalServiceRepository;
import com.coworkhub.persistence.repository.BookingItemRepository;
import com.coworkhub.persistence.repository.BookingRepository;
import com.coworkhub.persistence.repository.LocationRepository;
import com.coworkhub.persistence.repository.MemberRepository;
import com.coworkhub.persistence.repository.MembershipPlanRepository;
import com.coworkhub.persistence.repository.RoomEquipmentRepository;
import com.coworkhub.persistence.repository.RoomRepository;
import com.coworkhub.persistence.repository.UserAccountRepository;
import com.coworkhub.presentation.dto.BookingCreateRequest;
import com.coworkhub.presentation.dto.BookingResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class BookingCancelTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2030, 6, 3, 8, 0);

    @Autowired
    private BookingRepository bookingRepository;
    @Autowired
    private RoomRepository roomRepository;
    @Autowired
    private MemberRepository memberRepository;
    @Autowired
    private AdditionalServiceRepository additionalServiceRepository;
    @Autowired
    private LocationRepository locationRepository;
    @Autowired
    private MembershipPlanRepository planRepository;
    @Autowired
    private BookingItemRepository bookingItemRepository;
    @Autowired
    private RoomEquipmentRepository roomEquipmentRepository;
    @Autowired
    private UserAccountRepository userAccountRepository;

    private BookingService bookingService;
    private Room room;
    private Member member;

    @BeforeEach
    void setUp() {
        bookingItemRepository.deleteAll();
        bookingRepository.deleteAll();
        roomEquipmentRepository.deleteAll();
        userAccountRepository.deleteAll();
        memberRepository.deleteAll();
        roomRepository.deleteAll();
        additionalServiceRepository.deleteAll();
        planRepository.deleteAll();
        locationRepository.deleteAll();
        bookingItemRepository.flush();
        bookingRepository.flush();
        roomEquipmentRepository.flush();
        userAccountRepository.flush();
        memberRepository.flush();
        roomRepository.flush();
        additionalServiceRepository.flush();
        planRepository.flush();
        locationRepository.flush();

        Clock fixedClock = Clock.fixed(NOW.atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        bookingService = new BookingServiceImpl(bookingRepository, roomRepository, memberRepository,
                additionalServiceRepository, fixedClock);

        Location location = locationRepository.save(new Location("Sede Central", "Bogota", "Calle 1",
                LocalTime.of(7, 0), LocalTime.of(21, 0)));
        room = roomRepository.save(new Room("Sala 1", RoomType.MEETING_ROOM, 8, new BigDecimal("20.00"), true,
                location));
        MembershipPlan plan = planRepository
                .save(new MembershipPlan("Sin horas incluidas", 0, BigDecimal.ZERO, 10));
        member = memberRepository.save(new Member("1001", "Ana Gomez", "ana@example.com", MemberStatus.ACTIVE, plan));
    }

    @Test
    void cancelWithMoreThan24HoursNoticeIsFree() {
        BookingResponse created = createBooking(NOW.plusDays(1).withHour(10), NOW.plusDays(1).withHour(12));
        assertThat(created.roomCost()).isEqualByComparingTo("40.00");

        BookingResponse cancelled = bookingService.cancel(created.id());
        assertThat(cancelled.status()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(cancelled.cancellationFee()).isEqualByComparingTo("0.00");
    }

    @Test
    void cancelBetween2And24HoursChargesHalfRoomCost() {
        BookingResponse created = createBooking(NOW.plusHours(5), NOW.plusHours(7));

        BookingResponse cancelled = bookingService.cancel(created.id());
        assertThat(cancelled.status()).isEqualTo(BookingStatus.CANCELLED);
        assertThat(cancelled.cancellationFee()).isEqualByComparingTo("20.00");
    }

    @Test
    void cancelWithLessThan2HoursNoticeReturns409() {
        BookingResponse created = createBooking(NOW.plusHours(1), NOW.plusHours(2));

        assertThatThrownBy(() -> bookingService.cancel(created.id()))
                .isInstanceOf(BusinessRuleException.class)
                .satisfies(ex -> assertThat(((BusinessRuleException) ex).getCodigo()).isEqualTo("RN-08"));
    }

    @Test
    void cancelAfterStartReturns409() {
        Booking started = bookingRepository.save(new Booking(NOW.minusHours(1), NOW.plusHours(1), 2,
                BookingStatus.CONFIRMED, new BigDecimal("40.00"), BigDecimal.ZERO, new BigDecimal("40.00"),
                BigDecimal.ZERO, room, member));

        assertThatThrownBy(() -> bookingService.cancel(started.getId()))
                .isInstanceOf(BusinessRuleException.class)
                .satisfies(ex -> assertThat(((BusinessRuleException) ex).getCodigo()).isEqualTo("RN-08"));
    }

    @Test
    void invalidTransitionsReturn409Rn09() {
        BookingResponse created = createBooking(NOW.plusDays(1).withHour(10), NOW.plusDays(1).withHour(12));
        bookingService.cancel(created.id());

        assertThatThrownBy(() -> bookingService.confirm(created.id()))
                .isInstanceOf(BusinessRuleException.class)
                .satisfies(ex -> assertThat(((BusinessRuleException) ex).getCodigo()).isEqualTo("RN-09"));
        assertThatThrownBy(() -> bookingService.complete(created.id()))
                .isInstanceOf(BusinessRuleException.class)
                .satisfies(ex -> assertThat(((BusinessRuleException) ex).getCodigo()).isEqualTo("RN-09"));
    }

    private BookingResponse createBooking(LocalDateTime start, LocalDateTime end) {
        return bookingService.create(new BookingCreateRequest(member.getId(), room.getId(), start, end, 2, List.of()));
    }
}
