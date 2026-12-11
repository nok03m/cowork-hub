package com.coworkhub;

import com.coworkhub.persistence.entity.Location;
import com.coworkhub.persistence.entity.Member;
import com.coworkhub.persistence.entity.MemberStatus;
import com.coworkhub.persistence.entity.MembershipPlan;
import com.coworkhub.persistence.entity.Role;
import com.coworkhub.persistence.entity.Room;
import com.coworkhub.persistence.entity.RoomType;
import com.coworkhub.persistence.entity.UserAccount;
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
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.profiles.active=securitytest")
@AutoConfigureMockMvc
class SecurityApiTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private PasswordEncoder passwordEncoder;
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

    private Member ana;
    private Member luis;
    private Room room;

    @BeforeEach
    void setUp() {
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

        MembershipPlan plan = planRepository
                .save(new MembershipPlan("Pro", 30, new BigDecimal("20.00"), 5));
        ana = memberRepository.save(new Member("1001", "Ana Gomez", "ana@example.com", MemberStatus.ACTIVE, plan));
        luis = memberRepository.save(new Member("1002", "Luis Perez", "luis@example.com", MemberStatus.ACTIVE, plan));
        userAccountRepository.save(new UserAccount("admin", passwordEncoder.encode("admin123"), Role.ADMIN, null));
        userAccountRepository.save(new UserAccount("ana", passwordEncoder.encode("member123"), Role.MEMBER, ana));
        userAccountRepository.save(new UserAccount("luis", passwordEncoder.encode("member123"), Role.MEMBER, luis));

        Location location = locationRepository.save(new Location("Sede Central", "Bogota", "Calle 1",
                LocalTime.of(7, 0), LocalTime.of(21, 0)));
        room = roomRepository.save(new Room("Sala 1", RoomType.MEETING_ROOM, 8, new BigDecimal("20.00"), true,
                location));
    }

    @Test
    void loginReturnsJwtAndPerfilShowsUserData() throws Exception {
        String token = login("ana", "member123");

        mockMvc.perform(get("/auth/perfil").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("ana"))
                .andExpect(jsonPath("$.role").value("MEMBER"))
                .andExpect(jsonPath("$.memberId").value(ana.getId().intValue()));
    }

    @Test
    void invalidCredentialsAndMissingOrTamperedTokenReturn401() throws Exception {
        mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"ana\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("UNAUTHORIZED"));

        mockMvc.perform(get("/api/sedes"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("UNAUTHORIZED"));

        mockMvc.perform(get("/api/sedes").header("Authorization", "Bearer tampered.token.value"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("UNAUTHORIZED"));
    }

    @Test
    void onlyAdminCanManageCatalogs() throws Exception {
        String memberToken = login("ana", "member123");
        String adminToken = login("admin", "admin123");
        String body = """
                {"name":"Sede Nueva","city":"Bogota","address":"Calle 9","openingTime":"07:00:00","closingTime":"21:00:00"}
                """;

        mockMvc.perform(post("/api/sedes").header("Authorization", "Bearer " + memberToken)
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("FORBIDDEN"));

        mockMvc.perform(post("/api/sedes").header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
    }

    @Test
    void memberCanOnlyAccessOwnData() throws Exception {
        String anaToken = login("ana", "member123");

        mockMvc.perform(get("/api/miembros/{id}", ana.getId()).header("Authorization", "Bearer " + anaToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ana.getId().intValue()));

        mockMvc.perform(get("/api/miembros/{id}", luis.getId()).header("Authorization", "Bearer " + anaToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("FORBIDDEN"));

        LocalDate tomorrow = LocalDate.now().plusDays(1);
        mockMvc.perform(post("/api/reservas").header("Authorization", "Bearer " + anaToken)
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"memberId":%d,"roomId":%d,"startTime":"%sT10:00:00","endTime":"%sT11:00:00","attendees":2}
                        """.formatted(luis.getId(), room.getId(), tomorrow, tomorrow)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("FORBIDDEN"));
    }

    @Test
    void swaggerDocsArePublicAndGrouped() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("CoWorkHub API"));

        mockMvc.perform(get("/v3/api-docs/bookings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths").exists());

        MvcResult result = mockMvc.perform(get("/doc/swagger-ui.html")).andReturn();
        assertThat(result.getResponse().getStatus()).isIn(200, 302);
    }

    private String login(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, password)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.token");
    }
}
