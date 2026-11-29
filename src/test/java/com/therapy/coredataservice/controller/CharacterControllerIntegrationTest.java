package com.therapy.coredataservice.controller;

import com.therapy.coredataservice.entity.AnimationTrigger;
import com.therapy.coredataservice.entity.CharacterEntity;
import com.therapy.coredataservice.entity.Therapist;
import com.therapy.coredataservice.repository.AnimationTriggerRepository;
import com.therapy.coredataservice.repository.CharacterRepository;
import com.therapy.coredataservice.security.InternalApiKeyFilter;
import com.therapy.coredataservice.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:character_controller_integration_test;DB_CLOSE_DELAY=-1;MODE=PostgreSQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "app.security.internal-service-key=test-internal-key"
})
class CharacterControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CharacterRepository characterRepository;

    @Autowired
    private AnimationTriggerRepository animationTriggerRepository;

    @Autowired
    private JwtService jwtService;

    private String therapistBearerToken;

    @BeforeEach
    void setUp() {
        characterRepository.deleteAll();
        animationTriggerRepository.deleteAll();

        AnimationTrigger wave = animationTriggerRepository.save(new AnimationTrigger(
                "WAVE_HELLO",
                "נפנוף לשלום",
                "השתמש בתחילת שיחה או בפרידה מהילד"
        ));
        AnimationTrigger listen = animationTriggerRepository.save(new AnimationTrigger(
                "IDLE_LISTEN",
                "הקשבה",
                "השתמש כאשר הדמות מקשיבה או שואלת שאלה רגועה"
        ));

        CharacterEntity astro = new CharacterEntity(
                "char_astro",
                "אסטרו החוקר מהחלל",
                "דמות סקרנית, חמה ומעודדת המדברת בשפה מותאמת לילדים",
                "SECRET_PERSONALITY_PROMPT_DO_NOT_EXPOSE_IN_CONTRACT_1",
                "voice_astro_he_01",
                "Astro3DModel",
                List.of(wave, listen)
        );
        astro.setAvatarUrl("https://cdn.example.com/characters/char_astro.png");

        CharacterEntity rex = new CharacterEntity(
                "char_rex",
                "רקס הדינוזאור הידידותי",
                "דינוזאור שובב ורגוע",
                "SECRET_REX_PROMPT",
                "voice_rex_he_01",
                "Rex3DModel",
                List.of(wave)
        );
        rex.setAvatarUrl(null);

        characterRepository.saveAll(List.of(astro, rex));

        Therapist therapist = new Therapist();
        therapist.setId(UUID.randomUUID());
        therapist.setEmail("therapist@clinic.co.il");
        String token = jwtService.generateToken(therapist);
        therapistBearerToken = "Bearer " + token;
    }

    @Test
    void getCharactersRequiresValidTherapistJwt() throws Exception {
        mockMvc.perform(get("/api/v1/characters"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.path").value("/api/v1/characters"));

        mockMvc.perform(get("/api/v1/characters")
                        .header(InternalApiKeyFilter.HEADER_NAME, "test-internal-key"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getCharactersReturnsExactContractFieldsIncludingAvatarUrlAndNullableAvatarUrl() throws Exception {
        mockMvc.perform(get("/api/v1/characters")
                        .header(HttpHeaders.AUTHORIZATION, therapistBearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id").value("char_astro"))
                .andExpect(jsonPath("$[0].name").value("אסטרו החוקר מהחלל"))
                .andExpect(jsonPath("$[0].description").value("דמות סקרנית, חמה ומעודדת המדברת בשפה מותאמת לילדים"))
                .andExpect(jsonPath("$[0].unityModelAssetId").value("Astro3DModel"))
                .andExpect(jsonPath("$[0].avatarUrl").value("https://cdn.example.com/characters/char_astro.png"))
                .andExpect(jsonPath("$[0].voiceConfigId").value("voice_astro_he_01"))
                .andExpect(jsonPath("$[0].personalityProfilePrompt").doesNotExist())
                .andExpect(jsonPath("$[0].availableAnimations", hasSize(2)))
                .andExpect(jsonPath("$[0].availableAnimations[0].animationTriggerId").value("WAVE_HELLO"))
                .andExpect(jsonPath("$[0].availableAnimations[0].displayName").value("נפנוף לשלום"))
                .andExpect(jsonPath("$[0].availableAnimations[0].aiUsageDescription").value("השתמש בתחילת שיחה או בפרידה מהילד"))
                .andExpect(jsonPath("$[1].id").value("char_rex"))
                .andExpect(jsonPath("$[1].avatarUrl").value(nullValue()));
    }

    @Test
    void getCharacterByIdReturns200WhenFoundAnd404WhenMissing() throws Exception {
        mockMvc.perform(get("/api/v1/characters/char_astro")
                        .header(HttpHeaders.AUTHORIZATION, therapistBearerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("char_astro"))
                .andExpect(jsonPath("$.avatarUrl").value("https://cdn.example.com/characters/char_astro.png"))
                .andExpect(jsonPath("$.voiceConfigId").value("voice_astro_he_01"))
                .andExpect(jsonPath("$.unityModelAssetId").value("Astro3DModel"))
                .andExpect(jsonPath("$.personalityProfilePrompt").doesNotExist())
                .andExpect(jsonPath("$.availableAnimations", hasSize(2)));

        mockMvc.perform(get("/api/v1/characters/non_existent_char")
                        .header(HttpHeaders.AUTHORIZATION, therapistBearerToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.path").value("/api/v1/characters/non_existent_char"));
    }
}
