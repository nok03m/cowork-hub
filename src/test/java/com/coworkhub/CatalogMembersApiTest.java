package com.coworkhub;

import com.coworkhub.persistence.entity.AdditionalService;
import com.coworkhub.persistence.entity.Booking;
import com.coworkhub.persistence.entity.BookingStatus;
import com.coworkhub.persistence.entity.Equipment;
import com.coworkhub.persistence.entity.Location;
import com.coworkhub.persistence.entity.MemberStatus;
import com.coworkhub.persistence.entity.Room;
import com.coworkhub.persistence.entity.RoomType;
import com.coworkhub.persistence.entity.Role;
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

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestSecurityConfig.class)
class CatalogMembersApiTest {

    @Autowired
    private MockMvc mockMvc;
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
    void createLocationReturns201AndBlankNameReturns400() throws Exception {
        mockMvc.perform(post("/api/sedes").contentType(MediaType.APPLICATION_JSON).content("""
                {"name":"Sede Central","city":"Bogota","address":"Calle 1","openingTime":"07:00:00","closingTime":"21:00:00"}
                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.name").value("Sede Central"));

        mockMvc.perform(post("/api/sedes").contentType(MediaType.APPLICATION_JSON).content("""
                {"city":"Bogota","address":"Calle 1","openingTime":"07:00:00","closingTime":"21:00:00"}
                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("VALIDATION_ERROR"));
    }

    @Test
    void duplicateEquipmentNameReturns409Rn11() throws Exception {
        mockMvc.perform(post("/api/equipamientos").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Proyector\"}")).andExpect(status().isCreated());

        mockMvc.perform(post("/api/equipamientos").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"proyector\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("RN-11"));
    }

    @Test
    void deleteLocationWithRoomsReturns409Rn12() throws Exception {
        Long locationId = createLocation();
        mockMvc.perform(post("/api/salas").contentType(MediaType.APPLICATION_JSON).content("""
                {"name":"Sala 1","type":"MEETING_ROOM","capacity":8,"hourlyRate":20.00,"active":true,"locationId":%d,"equipmentIds":[]}
                """.formatted(locationId))).andExpect(status().isCreated());

        mockMvc.perform(delete("/api/sedes/{id}", locationId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("RN-12"));
    }

    @Test
    void createMemberAlsoCreatesBcryptedUserAccount() throws Exception {
        Long planId = createPlan();
        mockMvc.perform(post("/api/miembros").contentType(MediaType.APPLICATION_JSON).content("""
                {"documentNumber":"1001","fullName":"Ana Gomez","email":"ana@example.com","planId":%d,"username":"ana","password":"member123"}
                """.formatted(planId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("ana"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        var account = userAccountRepository.findByUsernameIgnoreCase("ana").orElseThrow();
        assertThat(account.getRole()).isEqualTo(Role.MEMBER);
        assertThat(account.getPassword()).startsWith("$2a$").isNotEqualTo("member123");
        assertThat(account.getMember()).isNotNull();
    }

    @Test
    void suspendedFilterAndMonthlyConsumption() throws Exception {
        Long planId = createPlan();
        Long anaId = createMember(planId, "1001", "Ana Gomez", "ana@example.com", "ana");
        createMember(planId, "1002", "Luis Perez", "luis@example.com", "luis");

        mockMvc.perform(patch("/api/miembros/{id}/suspender", anaId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUSPENDED"));

        mockMvc.perform(get("/api/miembros").param("estado", "SUSPENDED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(anaId.intValue()));

        Location location = locationRepository.save(new Location("Sede X", "Bogota", "Calle 2",
                LocalTime.of(7, 0), LocalTime.of(21, 0)));
        Room room = roomRepository.save(new Room("Sala X", RoomType.MEETING_ROOM, 8, new BigDecimal("20.00"), true,
                location));
        var ana = memberRepository.findById(anaId).orElseThrow();
        bookingRepository.save(new Booking(LocalDateTime.of(2030, 6, 10, 10, 0),
                LocalDateTime.of(2030, 6, 10, 12, 0), 3, BookingStatus.CONFIRMED, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, room, ana));
        assertThat(MemberStatus.SUSPENDED).isEqualTo(ana.getStatus());

        mockMvc.perform(get("/api/miembros/{id}/consumo", anaId).param("mes", "2030-06"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.includedHours").value(10.00))
                .andExpect(jsonPath("$.usedHours").value(2.00))
                .andExpect(jsonPath("$.remainingHours").value(8.00))
                .andExpect(jsonPath("$.overageHours").value(0.00));
    }

    private Long createLocation() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/sedes").contentType(MediaType.APPLICATION_JSON).content("""
                {"name":"Sede Central","city":"Bogota","address":"Calle 1","openingTime":"07:00:00","closingTime":"21:00:00"}
                """)).andExpect(status().isCreated()).andReturn();
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.id")).longValue();
    }

    private Long createPlan() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/planes").contentType(MediaType.APPLICATION_JSON).content("""
                {"name":"Basico","includedHoursPerMonth":10,"overageDiscount":0.00,"maxActiveBookings":3}
                """)).andExpect(status().isCreated()).andReturn();
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.id")).longValue();
    }

    private Long createMember(Long planId, String document, String name, String email, String username)
            throws Exception {
        MvcResult result = mockMvc.perform(post("/api/miembros").contentType(MediaType.APPLICATION_JSON).content("""
                {"documentNumber":"%s","fullName":"%s","email":"%s","planId":%d,"username":"%s","password":"member123"}
                """.formatted(document, name, email, planId, username))).andExpect(status().isCreated()).andReturn();
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.id")).longValue();
    }
}
