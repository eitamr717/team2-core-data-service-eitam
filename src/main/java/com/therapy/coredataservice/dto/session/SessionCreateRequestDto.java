package com.therapy.coredataservice.dto.session;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * Contract 1.4 request DTO for POST /api/v1/sessions.
 * Does not include therapistId; therapist ownership is strictly derived from the authenticated JWT.
 */
public class SessionCreateRequestDto {

    @NotNull(message = "patientId is required")
    private UUID patientId;

    @NotBlank(message = "characterId is required")
    private String characterId;

    @NotBlank(message = "sessionGoals is required")
    private String sessionGoals;

    private String focusTopics;

    private String sensitiveBoundaries;

    public SessionCreateRequestDto() {
    }

    public SessionCreateRequestDto(
            UUID patientId,
            String characterId,
            String sessionGoals,
            String focusTopics,
            String sensitiveBoundaries
    ) {
        this.patientId = patientId;
        this.characterId = characterId;
        this.sessionGoals = sessionGoals;
        this.focusTopics = focusTopics;
        this.sensitiveBoundaries = sensitiveBoundaries;
    }

    public UUID getPatientId() {
        return patientId;
    }

    public void setPatientId(UUID patientId) {
        this.patientId = patientId;
    }

    public String getCharacterId() {
        return characterId;
    }

    public void setCharacterId(String characterId) {
        this.characterId = characterId;
    }

    public String getSessionGoals() {
        return sessionGoals;
    }

    public void setSessionGoals(String sessionGoals) {
        this.sessionGoals = sessionGoals;
    }

    public String getFocusTopics() {
        return focusTopics;
    }

    public void setFocusTopics(String focusTopics) {
        this.focusTopics = focusTopics;
    }

    public String getSensitiveBoundaries() {
        return sensitiveBoundaries;
    }

    public void setSensitiveBoundaries(String sensitiveBoundaries) {
        this.sensitiveBoundaries = sensitiveBoundaries;
    }
}
