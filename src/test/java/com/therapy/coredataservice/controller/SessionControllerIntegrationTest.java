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
import com.therapy.coredataservice.service.SessionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:session_controller_integration_test;DB_CLOSE_DELAY=-1;MODE=PostgreSQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "app.security.internal-service-key=test-internal-key"
})
class SessionControllerIntegrationTest {

    private static final String INTERNAL_KEY = "test-internal-key";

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

    private UUID therapistAId;
    private String tokenA;
    private Patient patientA;

    private UUID therapistBId;
    private String tokenB;
    private Patient patientB;

    @BeforeEach
    void setUp() throws Exception {
        auditLogRepository.deleteAll();
        therapySessionRepository.deleteAll();
        patientRepository.deleteAll();
        therapistRepository.deleteAll();

        AuthContext authA = registerTherapist("therapist.a@clinic.co.il", "ד\"ר רונית לוי");
        this.therapistAId = authA.therapistId();
        this.tokenA = authA.token();
        this.patientA = savePatient(therapistAId, "נועם", 8);

        AuthContext authB = registerTherapist("therapist.b@clinic.co.il", "ד\"ר יואב כהן");
        this.therapistBId = authB.therapistId();
        this.tokenB = authB.token();
        this.patientB = savePatient(therapistBId, "מאיה", 9);
    }

    @Test
    void fullSessionLifecycleCreateCompleteReadPatchNotesAndHistory() throws Exception {
        // 1. POST /api/v1/sessions -> 201 Created with id and CREATED status
        String createPayload = """
                {
                  "patientId": "%s",
                  "characterId": "char_astro",
                  "sessionGoals": "לעודד את נועם לשתף חוויה אחת מההפסקה בבית הספר",
                  "focusTopics": "משחקים משותפים בהפסקה, איך מבקשים להצטרף למשחק",
                  "sensitiveBoundaries": "להימנע משאלות על אבא או על מעבר הדירה האחרון"
                }
                """.formatted(patientA.getId());

        MvcResult createResult = mockMvc.perform(post("/api/v1/sessions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(createPayload)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.patientId").value(patientA.getId().toString()))
                .andExpect(jsonPath("$.characterId").value("char_astro"))
                .andExpect(jsonPath("$.status").value("CREATED"))
                .andExpect(jsonPath("$.sessionGoals").value("לעודד את נועם לשתף חוויה אחת מההפסקה בבית הספר"))
                .andExpect(jsonPath("$.focusTopics").value("משחקים משותפים בהפסקה, איך מבקשים להצטרף למשחק"))
                .andExpect(jsonPath("$.sensitiveBoundaries").value("להימנע משאלות על אבא או על מעבר הדירה האחרון"))
                .andExpect(jsonPath("$.transcript").isArray())
                .andExpect(jsonPath("$.transcript.length()").value(0))
                .andReturn();

        JsonNode createdNode = objectMapper.readTree(createResult.getResponse().getContentAsString(StandardCharsets.UTF_8));
        UUID sessionId = UUID.fromString(createdNode.get("id").asText());

        // 2. Archive transcript via Contract 5 internal endpoint to verify word-for-word transcript retrieval
        String completePayload = """
                {
                  "startedAt": "2026-11-10T16:00:00Z",
                  "endedAt": "2026-11-10T16:20:30Z",
                  "durationSeconds": 1230,
                  "aiSummary": "סיכום פנימי",
                  "transcript": [
                    {
                      "sequenceNumber": 1,
                      "timestamp": "2026-11-10T16:00:05Z",
                      "speaker": "CHARACTER",
                      "content": "היי נועם! איזה כיף שנפגשנו היום!",
                      "ttsDirectives": "שמח, נלהב",
                      "animationTriggerId": "WAVE_HELLO"
                    },
                    {
                      "sequenceNumber": 2,
                      "timestamp": "2026-11-10T16:00:19Z",
                      "speaker": "CHILD",
                      "content": "לא ראיתי כוכבים, אבל בניתי חללית חדשה מלגו.",
                      "ttsDirectives": null,
                      "animationTriggerId": null
                    },
                    {
                      "sequenceNumber": 3,
                      "timestamp": "2026-11-10T16:00:25Z",
                      "speaker": "THERAPIST_STEERING",
                      "content": "תחמיא לו על החללית ותשאל אם סיפר עליה בהפסקה",
                      "ttsDirectives": null,
                      "animationTriggerId": null
                    }
                  ]
                }
                """;

        mockMvc.perform(post("/internal/api/v1/sessions/{sessionId}/complete", sessionId)
                        .header(InternalApiKeyFilter.HEADER_NAME, INTERNAL_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(completePayload)))
                .andExpect(status().isOk());

        // 3. PATCH /api/v1/sessions/{sessionId}/notes -> 200 OK
        String notesPayload = """
                {
                  "therapistSessionNotes": "נועם הגיב היטב לאסטרו ונפתח לגבי הקושי בהפסקות."
                }
                """;

        mockMvc.perform(patch("/api/v1/sessions/{sessionId}/notes", sessionId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(notesPayload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(sessionId.toString()))
                .andExpect(jsonPath("$.therapistSessionNotes").value("נועם הגיב היטב לאסטרו ונפתח לגבי הקושי בהפסקות."));

        // 4. GET /api/v1/sessions/{sessionId} -> 200 OK with full transcript & updated notes
        mockMvc.perform(get("/api/v1/sessions/{sessionId}", sessionId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(sessionId.toString()))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.durationSeconds").value(1230))
                .andExpect(jsonPath("$.therapistSessionNotes").value("נועם הגיב היטב לאסטרו ונפתח לגבי הקושי בהפסקות."))
                .andExpect(jsonPath("$.transcript.length()").value(3))
                .andExpect(jsonPath("$.transcript[0].sequenceNumber").value(1))
                .andExpect(jsonPath("$.transcript[0].speaker").value("CHARACTER"))
                .andExpect(jsonPath("$.transcript[0].content").value("היי נועם! איזה כיף שנפגשנו היום!"))
                .andExpect(jsonPath("$.transcript[0].ttsDirectives").value("שמח, נלהב"))
                .andExpect(jsonPath("$.transcript[0].animationTriggerId").value("WAVE_HELLO"))
                .andExpect(jsonPath("$.transcript[1].sequenceNumber").value(2))
                .andExpect(jsonPath("$.transcript[1].speaker").value("CHILD"))
                .andExpect(jsonPath("$.transcript[2].sequenceNumber").value(3))
                .andExpect(jsonPath("$.transcript[2].speaker").value("THERAPIST_STEERING"));

        // 5. Add a second, newer session to verify chronological ordering in GET /api/v1/patients/{patientId}/sessions
        TherapySession newerSession = new TherapySession();
        newerSession.setPatientId(patientA.getId());
        newerSession.setTherapistId(therapistAId);
        newerSession.setCharacterId("char_rex");
        newerSession.setStatus(SessionStatus.ACTIVE);
        newerSession.setSessionGoals("מפגש המשך");
        newerSession.setStartedAt(Instant.parse("2026-11-20T16:00:00Z"));
        newerSession = therapySessionRepository.save(newerSession);

        mockMvc.perform(get("/api/v1/patients/{patientId}/sessions", patientA.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(newerSession.getId().toString()))
                .andExpect(jsonPath("$[1].id").value(sessionId.toString()));

        // 6. Verify audit log entries were recorded for all 4 operations
        List<AuditLog> auditLogs = auditLogRepository.findAllByTherapistIdOrderByTimestampDesc(therapistAId);
        assertThat(auditLogs)
                .extracting(AuditLog::getAction)
                .containsExactlyInAnyOrder(
                        SessionService.ACTION_CREATE_SESSION,
                        SessionService.ACTION_UPDATE_SESSION_NOTES,
                        SessionService.ACTION_READ_SESSION,
                        SessionService.ACTION_LIST_PATIENT_SESSIONS
                );
    }

    @Test
    void tenantIsolationPreventsCrossTherapistAccessAcrossAllFourEndpoints() throws Exception {
        TherapySession sessionA = new TherapySession();
        sessionA.setPatientId(patientA.getId());
        sessionA.setTherapistId(therapistAId);
        sessionA.setCharacterId("char_astro");
        sessionA.setStatus(SessionStatus.CREATED);
        sessionA.setSessionGoals("מטרות פרטיות");
        sessionA = therapySessionRepository.save(sessionA);

        // Therapist B tries to create session for Therapist A's patient -> 403 Forbidden
        String createForOtherPatient = """
                {
                  "patientId": "%s",
                  "characterId": "char_astro",
                  "sessionGoals": "ניסיון גישה לא מורשה"
                }
                """.formatted(patientA.getId());

        mockMvc.perform(post("/api/v1/sessions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(createForOtherPatient)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.path").value("/api/v1/sessions"));

        // Therapist B tries to list Therapist A's patient's sessions -> 403 Forbidden
        mockMvc.perform(get("/api/v1/patients/{patientId}/sessions", patientA.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // Therapist B tries to read Therapist A's session -> 403 Forbidden
        mockMvc.perform(get("/api/v1/sessions/{sessionId}", sessionA.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // Therapist B tries to patch notes on Therapist A's session -> 403 Forbidden
        mockMvc.perform(patch("/api/v1/sessions/{sessionId}/notes", sessionA.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("{\"therapistSessionNotes\":\"אסור\"}")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void nonExistentResourcesReturn404WithStandardApiErrorFormat() throws Exception {
        UUID missingId = UUID.randomUUID();

        // Missing patient on create
        mockMvc.perform(post("/api/v1/sessions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("""
                                {
                                  "patientId": "%s",
                                  "characterId": "char_astro",
                                  "sessionGoals": "מטרה"
                                }
                                """.formatted(missingId))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        // Missing character on create
        mockMvc.perform(post("/api/v1/sessions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("""
                                {
                                  "patientId": "%s",
                                  "characterId": "char_does_not_exist",
                                  "sessionGoals": "מטרה"
                                }
                                """.formatted(patientA.getId()))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        // Missing patient on list sessions
        mockMvc.perform(get("/api/v1/patients/{patientId}/sessions", missingId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        // Missing session on get & patch notes
        mockMvc.perform(get("/api/v1/sessions/{sessionId}", missingId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        mockMvc.perform(patch("/api/v1/sessions/{sessionId}/notes", missingId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("{\"therapistSessionNotes\":\"הערה\"}")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void authenticationAndValidationErrorsReturn401And400() throws Exception {
        UUID anyId = UUID.randomUUID();

        // Unauthenticated requests -> 401
        mockMvc.perform(post("/api/v1/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("{}")))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/sessions/{sessionId}", anyId))
                .andExpect(status().isUnauthorized());

        // Internal service key is rejected on Contract 1 therapist session endpoints -> 401
        mockMvc.perform(get("/api/v1/sessions/{sessionId}", anyId)
                        .header(InternalApiKeyFilter.HEADER_NAME, INTERNAL_KEY))
                .andExpect(status().isUnauthorized());

        // Invalid create payload -> 400
        mockMvc.perform(post("/api/v1/sessions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("{\"characterId\":\"\",\"sessionGoals\":\"\"}")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // Missing therapistSessionNotes field on PATCH /notes -> 400
        TherapySession session = new TherapySession();
        session.setPatientId(patientA.getId());
        session.setTherapistId(therapistAId);
        session.setCharacterId("char_astro");
        session.setStatus(SessionStatus.CREATED);
        session.setSessionGoals("מטרה");
        session = therapySessionRepository.save(session);

        mockMvc.perform(patch("/api/v1/sessions/{sessionId}/notes", session.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("{}")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    private AuthContext registerTherapist(String email, String fullName) throws Exception {
        String body = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("{\"email\":\"%s\",\"password\":\"Password123!\",\"fullName\":\"%s\"}"
                                .formatted(email, fullName.replace("\"", "\\\"")))))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);

        JsonNode node = objectMapper.readTree(body);
        return new AuthContext(
                UUID.fromString(node.get("therapist").get("id").asText()),
                node.get("accessToken").asText()
        );
    }

    private Patient savePatient(UUID therapistId, String alias, int age) {
        Patient patient = new Patient();
        patient.setTherapistId(therapistId);
        patient.setDisplayAlias(alias);
        patient.setAge(age);
        return patientRepository.save(patient);
    }

    private static byte[] json(String raw) {
        return raw.getBytes(StandardCharsets.UTF_8);
    }

    private record AuthContext(UUID therapistId, String token) {
    }
}
