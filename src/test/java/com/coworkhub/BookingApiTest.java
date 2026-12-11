package com.coworkhub;

import com.coworkhub.business.exception.BusinessRuleException;
import com.coworkhub.business.service.BookingService;
import com.coworkhub.persistence.repository.AdditionalServiceRepository;
import com.coworkhub.persistence.repository.BookingItemRepository;
import com.coworkhub.persistence.repository.BookingRepository;
import com.coworkhub.persistence.repository.EquipmentRepository;
import com.coworkhub.persistence.repository.LocationRepository;
import com.coworkhub.persistence.repository.MemberRepository;
import com.coworkhub.persistence.repository.MembershipPlanRepository;
import com.coworkhub.persistence.repository.RoomEquipmentRepository;
import com.coworkhub.persistence.repository.RoomRepository;
import com.coworkhub.persistence.repository.UserAccountRepository;
import com.coworkhub.presentation.dto.BookingCreateRequest;
import com.coworkhub.presentation.dto.BookingItemRequest;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestSecurityConfig.class)
class BookingApiTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private BookingService bookingService;
    @Autowired
    private BookingItemRepository bookingItemRepository;
    @Autowired
    private BookingRepository bookingRepository;
    @Autowired
    private RoomEquipmentRepository roomEquipmentRepository;
    @Autowired
    private UserAccountRepository userAccountRepository;
    @Autowired
    private MemberRepository memberRepository;
    @Autowired
    private RoomRepository roomRepository;
    @Autowired
    private AdditionalServiceRepository additionalServiceRepository;
    @Autowired
    private EquipmentRepository equipmentRepository;
    @Autowired
    private MembershipPlanRepository planRepository;
    @Autowired
    private LocationRepository locationRepository;

    @BeforeEach
    void cleanDatabase() {
        bookingItemRepository.deleteAll();
        bookingRepository.deleteAll();
        roomEquipmentRepository.deleteAll();
        userAccountRepository.deleteAll();
        memberRepository.deleteAll();
        roomRepository.deleteAll();
        additionalServiceRepository.deleteAll();
        equipmentRepository.deleteAll();
        planRepository.deleteAll();
        locationRepository.deleteAll();
    }

    @Test
    void createBookingCalculatesCostWithIncludedHoursAndDiscount() throws Exception {
        Long locationId = createLocation();
        Long roomId = createRoom(locationId, "Sala 1", 20);
        Long planId = createPlan(2, "50.00", 5);
        Long memberId = createMember(planId, "1001", "ana@example.com", "ana");
        Long serviceId = createService();

        LocalDate tomorrow = LocalDate.now().plusDays(1);
        mockMvc.perform(post("/api/reservas").contentType(MediaType.APPLICATION_JSON).content("""
                {"memberId":%d,"roomId":%d,"startTime":"%s","endTime":"%s","attendees":4,
                 "items":[{"serviceId":%d,"quantity":2}]}
                """.formatted(memberId, roomId, at(tomorrow, 10), at(tomorrow, 13), serviceId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.roomCost").value(10.00))
                .andExpect(jsonPath("$.servicesCost").value(10.00))
                .andExpect(jsonPath("$.totalCost").value(20.00))
                .andExpect(jsonPath("$.items[0].appliedUnitPrice").value(5.00));
    }

    @Test
    void overlapReturns409Rn01ButTouchingBookingsAreAllowed() throws Exception {
        Long locationId = createLocation();
        Long roomId = createRoom(locationId, "Sala 1", 20);
        Long planId = createPlan(100, "0.00", 10);
        Long memberId = createMember(planId, "1001", "ana@example.com", "ana");
        LocalDate tomorrow = LocalDate.now().plusDays(1);

        createBooking(memberId, roomId, tomorrow, 10, 12);
        mockMvc.perform(post("/api/reservas").contentType(MediaType.APPLICATION_JSON)
                .content(bookingJson(memberId, roomId, tomorrow, 11, 12)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("RN-01"));

        mockMvc.perform(post("/api/reservas").contentType(MediaType.APPLICATION_JSON)
                .content(bookingJson(memberId, roomId, tomorrow, 12, 13)))
                .andExpect(status().isCreated());
    }

    @Test
    void invalidDurationAndOutsideOpeningHoursReturn409() throws Exception {
        Long locationId = createLocation();
        Long roomId = createRoom(locationId, "Sala 1", 20);
        Long planId = createPlan(100, "0.00", 10);
        Long memberId = createMember(planId, "1001", "ana@example.com", "ana");
        LocalDate tomorrow = LocalDate.now().plusDays(1);

        mockMvc.perform(post("/api/reservas").contentType(MediaType.APPLICATION_JSON).content("""
                {"memberId":%d,"roomId":%d,"startTime":"%s","endTime":"%s","attendees":2}
                """.formatted(memberId, roomId, at(tomorrow, 10), tomorrow.atTime(10, 45))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("RN-02"));

        mockMvc.perform(post("/api/reservas").contentType(MediaType.APPLICATION_JSON)
                .content(bookingJson(memberId, roomId, tomorrow, 6, 7)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("RN-03"));
    }

    @Test
    void suspendedMemberAndPlanLimitReturn409() throws Exception {
        Long locationId = createLocation();
        Long roomId = createRoom(locationId, "Sala 1", 20);
        Long planId = createPlan(100, "0.00", 1);
        Long memberId = createMember(planId, "1001", "ana@example.com", "ana");
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        LocalDate inTwoDays = LocalDate.now().plusDays(2);

        createBooking(memberId, roomId, tomorrow, 10, 11);
        mockMvc.perform(post("/api/reservas").contentType(MediaType.APPLICATION_JSON)
                .content(bookingJson(memberId, roomId, inTwoDays, 10, 11)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("RN-06"));

        mockMvc.perform(patch("/api/miembros/{id}/suspender", memberId)).andExpect(status().isOk());
        mockMvc.perform(post("/api/reservas").contentType(MediaType.APPLICATION_JSON)
                .content(bookingJson(memberId, roomId, inTwoDays, 12, 13)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("RN-05"));
    }

    @Test
    void itemsCanOnlyChangeWhilePending() throws Exception {
        Long locationId = createLocation();
        Long roomId = createRoom(locationId, "Sala 1", 20);
        Long planId = createPlan(100, "0.00", 10);
        Long memberId = createMember(planId, "1001", "ana@example.com", "ana");
        Long serviceId = createService();
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        Long bookingId = createBooking(memberId, roomId, tomorrow, 10, 11);

        mockMvc.perform(post("/api/reservas/{id}/servicios", bookingId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"serviceId\":%d,\"quantity\":2}".formatted(serviceId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.servicesCost").value(10.00));

        mockMvc.perform(post("/api/reservas/{id}/confirmar", bookingId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));

        mockMvc.perform(post("/api/reservas/{id}/servicios", bookingId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"serviceId\":%d,\"quantity\":1}".formatted(serviceId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("RN-10"));
    }

    @Test
    void availabilityExcludesBookedRooms() throws Exception {
        Long locationId = createLocation();
        Long busyRoomId = createRoom(locationId, "Sala Ocupada", 20);
        Long freeRoomId = createRoom(locationId, "Sala Libre", 20);
        Long planId = createPlan(100, "0.00", 10);
        Long memberId = createMember(planId, "1001", "ana@example.com", "ana");
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        createBooking(memberId, busyRoomId, tomorrow, 10, 12);

        mockMvc.perform(get("/api/disponibilidad").param("sedeId", locationId.toString())
                .param("fecha", tomorrow.toString()).param("horaInicio", "10:00:00").param("horaFin", "11:00:00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(freeRoomId.intValue()));
    }

    @Test
    void concurrentRequestsForSameScheduleProduceOneSuccessAndOneConflict() throws Exception {
        Long locationId = createLocation();
        Long roomId = createRoom(locationId, "Sala 1", 20);
        Long planId = createPlan(100, "0.00", 10);
        Long memberId = createMember(planId, "1001", "ana@example.com", "ana");
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        BookingCreateRequest request = new BookingCreateRequest(memberId, roomId, tomorrow.atTime(10, 0),
                tomorrow.atTime(12, 0), 2, List.of());

        AtomicInteger successes = new AtomicInteger();
        AtomicInteger conflicts = new AtomicInteger();
        CountDownLatch ready = new CountDownLatch(2);
        try (var executor = Executors.newFixedThreadPool(2)) {
            for (int i = 0; i < 2; i++) {
                executor.submit(() -> {
                    ready.countDown();
                    try {
                        ready.await();
                        bookingService.create(request);
                        successes.incrementAndGet();
                    } catch (BusinessRuleException ex) {
                        if ("RN-01".equals(ex.getCodigo())) {
                            conflicts.incrementAndGet();
                        }
                    } catch (Exception ex) {
                        // counted as neither; asserted below
                    }
                });
            }
        }
        assertThat(successes.get()).isEqualTo(1);
        assertThat(conflicts.get()).isEqualTo(1);
    }

    private String at(LocalDate date, int hour) {
        return date.atTime(hour, 0).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
    }

    private String bookingJson(Long memberId, Long roomId, LocalDate date, int startHour, int endHour) {
        return """
                {"memberId":%d,"roomId":%d,"startTime":"%s","endTime":"%s","attendees":2}
                """.formatted(memberId, roomId, at(date, startHour), at(date, endHour));
    }

    private Long createBooking(Long memberId, Long roomId, LocalDate date, int startHour, int endHour)
            throws Exception {
        MvcResult result = mockMvc.perform(post("/api/reservas").contentType(MediaType.APPLICATION_JSON)
                .content(bookingJson(memberId, roomId, date, startHour, endHour)))
                .andExpect(status().isCreated()).andReturn();
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.id")).longValue();
    }

    private Long createLocation() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/sedes").contentType(MediaType.APPLICATION_JSON).content("""
                {"name":"Sede Central","city":"Bogota","address":"Calle 1","openingTime":"07:00:00","closingTime":"21:00:00"}
                """)).andExpect(status().isCreated()).andReturn();
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.id")).longValue();
    }

    private Long createRoom(Long locationId, String name, int hourlyRate) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/salas").contentType(MediaType.APPLICATION_JSON).content("""
                {"name":"%s","type":"MEETING_ROOM","capacity":8,"hourlyRate":%d.00,"active":true,"locationId":%d,"equipmentIds":[]}
                """.formatted(name, hourlyRate, locationId))).andExpect(status().isCreated()).andReturn();
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.id")).longValue();
    }

    private Long createPlan(int includedHours, String discount, int maxActive) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/planes").contentType(MediaType.APPLICATION_JSON).content("""
                {"name":"Plan %d-%s-%d","includedHoursPerMonth":%d,"overageDiscount":%s,"maxActiveBookings":%d}
                """.formatted(System.nanoTime() % 100000, discount, maxActive, includedHours, discount, maxActive)))
                .andExpect(status().isCreated()).andReturn();
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.id")).longValue();
    }

    private Long createMember(Long planId, String document, String email, String username) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/miembros").contentType(MediaType.APPLICATION_JSON).content("""
                {"documentNumber":"%s","fullName":"Ana Gomez","email":"%s","planId":%d,"username":"%s","password":"member123"}
                """.formatted(document, email, planId, username))).andExpect(status().isCreated()).andReturn();
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.id")).longValue();
    }

    private Long createService() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/servicios-adicionales").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Refrigerio\",\"unitPrice\":5.00}")).andExpect(status().isCreated()).andReturn();
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.id")).longValue();
    }
}
