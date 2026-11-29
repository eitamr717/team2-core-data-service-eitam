package com.therapy.coredataservice.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.therapy.coredataservice.entity.AuditLog;
import com.therapy.coredataservice.entity.Patient;
import com.therapy.coredataservice.entity.SessionStatus;
import com.therapy.coredataservice.entity.TherapySession;
import com.therapy.coredataservice.repository.AuditLogRepository;
import com.therapy.coredataservice.repository.PatientRepository;
import com.therapy.coredataservice.repository.TherapistRepository;
import com.therapy.coredataservice.repository.TherapySessionRepository;
import com.therapy.coredataservice.security.InternalApiKeyFilter;
import com.therapy.coredataservice.service.PatientService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:patient_crud_integration_test;DB_CLOSE_DELAY=-1;MODE=PostgreSQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "app.security.internal-service-key=test-internal-key"
})
class PatientControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TherapistRepository therapistRepository;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private TherapySessionRepository therapySessionRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @BeforeEach
    void cleanDb() {
        therapySessionRepository.deleteAll();
        patientRepository.deleteAll();
        auditLogRepository.deleteAll();
        therapistRepository.deleteAll();
    }

    @Test
    void fullPatientCrudLifecycleAndAuditLogging() throws Exception {
        RegisteredTherapist therapist = registerAndLogin("ronit@clinic.co.il", "ד\"ר רונית לוי");
        UUID spoofedTherapistId = UUID.randomUUID();

        // 1. POST /api/v1/patients (includes spoofed therapistId in body to prove it is ignored)
        String createPayload = """
                {
                  "therapistId": "%s",
                  "displayAlias": "נועם",
                  "personalDetails": "נועם כהן, כיתה ג', הופנה עקב קושי בהשתלבות חברתית",
                  "age": 8,
                  "emotionalBackground": "חרדה חברתית, נטייה להימנעות ממשחקים קבוצתיים בהפסקה",
                  "interestsAndSafeTopics": "חלל ואסטרונאוטים, לגו, כלבים",
                  "longTermGoals": "חיזוק תחושת המסוגלות החברתית ושיתוף רגשות תסכול",
                  "therapistNotes": "מגיב מצוין להומור עדין; נלחץ משאלות ישירות על ציונים.",
                  "preferredCharacterIds": ["char_astro", "char_rex"]
                }
                """.formatted(spoofedTherapistId);

        String createdBody = mockMvc.perform(post("/api/v1/patients")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + therapist.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPayload.getBytes(StandardCharsets.UTF_8)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.displayAlias").value("נועם"))
                .andExpect(jsonPath("$.personalDetails").value("נועם כהן, כיתה ג', הופנה עקב קושי בהשתלבות חברתית"))
                .andExpect(jsonPath("$.age").value(8))
                .andExpect(jsonPath("$.emotionalBackground").value("חרדה חברתית, נטייה להימנעות ממשחקים קבוצתיים בהפסקה"))
                .andExpect(jsonPath("$.interestsAndSafeTopics").value("חלל ואסטרונאוטים, לגו, כלבים"))
                .andExpect(jsonPath("$.longTermGoals").value("חיזוק תחושת המסוגלות החברתית ושיתוף רגשות תסכול"))
                .andExpect(jsonPath("$.therapistNotes").value("מגיב מצוין להומור עדין; נלחץ משאלות ישירות על ציונים."))
                .andExpect(jsonPath("$.preferredCharacterIds[0]").value("char_astro"))
                .andExpect(jsonPath("$.preferredCharacterIds[1]").value("char_rex"))
                .andExpect(jsonPath("$.therapistId").doesNotExist())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        UUID patientId = UUID.fromString(objectMapper.readTree(createdBody).get("id").asText());

        // Verify ownership in DB strictly matches JWT therapistId, NOT spoofed body therapistId
        Patient persisted = patientRepository.findById(patientId).orElseThrow();
        assertThat(persisted.getTherapistId()).isEqualTo(therapist.id()).isNotEqualTo(spoofedTherapistId);

        // 2. GET /api/v1/patients/{patientId}
        mockMvc.perform(get("/api/v1/patients/{patientId}", patientId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + therapist.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(patientId.toString()))
                .andExpect(jsonPath("$.displayAlias").value("נועם"))
                .andExpect(jsonPath("$.personalDetails").isNotEmpty())
                .andExpect(jsonPath("$.therapistNotes").isNotEmpty());

        // 3. PUT /api/v1/patients/{patientId}
        String updatePayload = """
                {
                  "displayAlias": "נועם",
                  "personalDetails": "נועם כהן, כיתה ד'",
                  "age": 9,
                  "emotionalBackground": "שיפור בהשתלבות חברתית",
                  "interestsAndSafeTopics": "חלל, לגו, כדורסל",
                  "longTermGoals": "הובלת יוזמה חברתית בכיתה",
                  "therapistNotes": "עדכון הערות שוטפות של המטפל לאחר מפגש 4.",
                  "preferredCharacterIds": ["char_astro"]
                }
                """;

        mockMvc.perform(put("/api/v1/patients/{patientId}", patientId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + therapist.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatePayload.getBytes(StandardCharsets.UTF_8)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(patientId.toString()))
                .andExpect(jsonPath("$.age").value(9))
                .andExpect(jsonPath("$.therapistNotes").value("עדכון הערות שוטפות של המטפל לאחר מפגש 4."))
                .andExpect(jsonPath("$.preferredCharacterIds.length()").value(1));

        // Add a session to verify lastSessionDate in summary endpoint
        Instant sessionStart = Instant.parse("2026-11-20T15:00:00Z");
        TherapySession session = new TherapySession();
        session.setPatientId(patientId);
        session.setTherapistId(therapist.id());
        session.setCharacterId("char_astro");
        session.setStatus(SessionStatus.COMPLETED);
        session.setStartedAt(sessionStart);
        therapySessionRepository.save(session);

        // 4. GET /api/v1/patients (summary view: id, displayAlias, age, lastSessionDate)
        mockMvc.perform(get("/api/v1/patients")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + therapist.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(patientId.toString()))
                .andExpect(jsonPath("$[0].displayAlias").value("נועם"))
                .andExpect(jsonPath("$[0].age").value(9))
                .andExpect(jsonPath("$[0].lastSessionDate").value("2026-11-20T15:00:00Z"))
                .andExpect(jsonPath("$[0].personalDetails").doesNotExist())
                .andExpect(jsonPath("$[0].therapistNotes").doesNotExist());

        // 5. Verify all 4 audit actions were persisted for this therapist
        List<AuditLog> logs = auditLogRepository.findAll();
        assertThat(logs)
                .filteredOn(log -> therapist.id().equals(log.getTherapistId()))
                .extracting(AuditLog::getAction)
                .containsExactlyInAnyOrder(
                        PatientService.ACTION_CREATE_PATIENT,
                        PatientService.ACTION_READ_PATIENT,
                        PatientService.ACTION_UPDATE_PATIENT,
                        PatientService.ACTION_LIST_PATIENTS
                );
    }

    @Test
    void enforcesStrictTenantIsolationBetweenTherapists() throws Exception {
        RegisteredTherapist therapistA = registerAndLogin("therapist.a@clinic.co.il", "מטפל א'");
        RegisteredTherapist therapistB = registerAndLogin("therapist.b@clinic.co.il", "מטפל ב'");

        String createPatientA = """
                {
                  "displayAlias": "ילד של מטפל א",
                  "personalDetails": "סודי ביותר",
                  "age": 7
                }
                """;
        String bodyA = mockMvc.perform(post("/api/v1/patients")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + therapistA.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPatientA.getBytes(StandardCharsets.UTF_8)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        UUID patientAId = UUID.fromString(objectMapper.readTree(bodyA).get("id").asText());

        String createPatientB = """
                {
                  "displayAlias": "ילד של מטפל ב",
                  "age": 10
                }
                """;
        mockMvc.perform(post("/api/v1/patients")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + therapistB.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPatientB.getBytes(StandardCharsets.UTF_8)))
                .andExpect(status().isCreated());

        // Therapist B lists only their own patient
        mockMvc.perform(get("/api/v1/patients")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + therapistB.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].displayAlias").value("ילד של מטפל ב"));

        // Therapist B cannot GET Therapist A's patient -> 403 Forbidden
        mockMvc.perform(get("/api/v1/patients/{patientId}", patientAId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + therapistB.token()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.path").value("/api/v1/patients/" + patientAId));

        // Therapist B cannot PUT Therapist A's patient -> 403 Forbidden, DB unchanged
        String maliciousUpdate = """
                {
                  "displayAlias": "נפרץ",
                  "age": 99
                }
                """;
        mockMvc.perform(put("/api/v1/patients/{patientId}", patientAId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + therapistB.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(maliciousUpdate.getBytes(StandardCharsets.UTF_8)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        Patient unchanged = patientRepository.findById(patientAId).orElseThrow();
        assertThat(unchanged.getDisplayAlias()).isEqualTo("ילד של מטפל א");
        assertThat(unchanged.getAge()).isEqualTo(7);
    }

    @Test
    void nonExistentPatientReturns404AndInvalidPayloadReturns400() throws Exception {
        RegisteredTherapist therapist = registerAndLogin("valid@clinic.co.il", "מטפל בדיקה");
        UUID missingId = UUID.randomUUID();

        mockMvc.perform(get("/api/v1/patients/{patientId}", missingId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + therapist.token()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.path").value("/api/v1/patients/" + missingId));

        mockMvc.perform(post("/api/v1/patients")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + therapist.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayAlias\":\"\",\"age\":-2}".getBytes(StandardCharsets.UTF_8)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.path").value("/api/v1/patients"));
    }

    @Test
    void rejectsMissingJwtOrInternalKeyOnPatientEndpoints() throws Exception {
        mockMvc.perform(get("/api/v1/patients"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/patients")
                        .header(InternalApiKeyFilter.HEADER_NAME, "test-internal-key"))
                .andExpect(status().isUnauthorized());
    }

    private RegisteredTherapist registerAndLogin(String email, String fullName) throws Exception {
        String registerPayload = """
                {
                  "email": "%s",
                  "password": "Password123!",
                  "fullName": "%s"
                }
                """.formatted(email, fullName.replace("\"", "\\\""));

        String response = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload.getBytes(StandardCharsets.UTF_8)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        JsonNode json = objectMapper.readTree(response);
        return new RegisteredTherapist(
                UUID.fromString(json.get("therapist").get("id").asText()),
                json.get("accessToken").asText()
        );
    }

    private record RegisteredTherapist(UUID id, String token) {
    }
}
