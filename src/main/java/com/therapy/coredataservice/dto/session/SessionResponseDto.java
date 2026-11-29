package com.therapy.coredataservice.dto.session;

import com.therapy.coredataservice.entity.SessionStatus;
import com.therapy.coredataservice.entity.TherapySession;
import com.therapy.coredataservice.entity.TranscriptEntry;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Contract 1.4 response DTO representing a therapy session (including session id, directives, notes, and transcript).
 */
public class SessionResponseDto {

    private UUID id;

    private UUID patientId;

    private String characterId;

    private SessionStatus status;

    private String sessionGoals;

    private String focusTopics;

    private String sensitiveBoundaries;

    private Instant startedAt;

    private Instant endedAt;

    private Long durationSeconds;

    private String therapistSessionNotes;

    private List<TranscriptEntryDto> transcript = new ArrayList<>();

    public SessionResponseDto() {
    }

    public SessionResponseDto(
            UUID id,
            UUID patientId,
            String characterId,
            SessionStatus status,
            String sessionGoals,
            String focusTopics,
            String sensitiveBoundaries,
            Instant startedAt,
            Instant endedAt,
            Long durationSeconds,
            String therapistSessionNotes,
            List<TranscriptEntryDto> transcript
    ) {
        this.id = id;
        this.patientId = patientId;
        this.characterId = characterId;
        this.status = status;
        this.sessionGoals = sessionGoals;
        this.focusTopics = focusTopics;
        this.sensitiveBoundaries = sensitiveBoundaries;
        this.startedAt = startedAt;
        this.endedAt = endedAt;
        this.durationSeconds = durationSeconds;
        this.therapistSessionNotes = therapistSessionNotes;
        this.transcript = transcript == null ? new ArrayList<>() : new ArrayList<>(transcript);
    }

    public static SessionResponseDto from(TherapySession session) {
        List<TranscriptEntryDto> mappedTranscript = session.getTranscript() == null
                ? List.of()
                : session.getTranscript().stream()
                .sorted(Comparator.comparing(
                        TranscriptEntry::getSequenceNumber,
                        Comparator.nullsLast(Comparator.naturalOrder())
                ))
                .map(TranscriptEntryDto::from)
                .toList();

        return new SessionResponseDto(
                session.getId(),
                session.getPatientId(),
                session.getCharacterId(),
                session.getStatus(),
                session.getSessionGoals(),
                session.getFocusTopics(),
                session.getSensitiveBoundaries(),
                session.getStartedAt(),
                session.getEndedAt(),
                session.getDurationSeconds(),
                session.getTherapistSessionNotes(),
                mappedTranscript
        );
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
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

    public SessionStatus getStatus() {
        return status;
    }

    public void setStatus(SessionStatus status) {
        this.status = status;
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

    public Instant getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(Instant startedAt) {
        this.startedAt = startedAt;
    }

    public Instant getEndedAt() {
        return endedAt;
    }

    public void setEndedAt(Instant endedAt) {
        this.endedAt = endedAt;
    }

    public Long getDurationSeconds() {
        return durationSeconds;
    }

    public void setDurationSeconds(Long durationSeconds) {
        this.durationSeconds = durationSeconds;
    }

    public String getTherapistSessionNotes() {
        return therapistSessionNotes;
    }

    public void setTherapistSessionNotes(String therapistSessionNotes) {
        this.therapistSessionNotes = therapistSessionNotes;
    }

    public List<TranscriptEntryDto> getTranscript() {
        return transcript;
    }

    public void setTranscript(List<TranscriptEntryDto> transcript) {
        this.transcript = transcript == null ? new ArrayList<>() : new ArrayList<>(transcript);
    }
}
