package com.therapy.coredataservice.dto.patient;

import com.therapy.coredataservice.entity.Patient;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Contract 1.2 full patient card response DTO returned to the authenticated owning therapist.
 */
public class PatientResponseDto {

    private UUID id;
    private String displayAlias;
    private String personalDetails;
    private Integer age;
    private String emotionalBackground;
    private String interestsAndSafeTopics;
    private String longTermGoals;
    private String therapistNotes;
    private List<String> preferredCharacterIds = new ArrayList<>();

    public PatientResponseDto() {
    }

    public PatientResponseDto(
            UUID id,
            String displayAlias,
            String personalDetails,
            Integer age,
            String emotionalBackground,
            String interestsAndSafeTopics,
            String longTermGoals,
            String therapistNotes,
            List<String> preferredCharacterIds
    ) {
        this.id = id;
        this.displayAlias = displayAlias;
        this.personalDetails = personalDetails;
        this.age = age;
        this.emotionalBackground = emotionalBackground;
        this.interestsAndSafeTopics = interestsAndSafeTopics;
        this.longTermGoals = longTermGoals;
        this.therapistNotes = therapistNotes;
        this.preferredCharacterIds = preferredCharacterIds == null
                ? new ArrayList<>()
                : new ArrayList<>(preferredCharacterIds);
    }

    public static PatientResponseDto from(Patient patient) {
        return new PatientResponseDto(
                patient.getId(),
                patient.getDisplayAlias(),
                patient.getPersonalDetails(),
                patient.getAge(),
                patient.getEmotionalBackground(),
                patient.getInterestsAndSafeTopics(),
                patient.getLongTermGoals(),
                patient.getTherapistNotes(),
                patient.getPreferredCharacterIds()
        );
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getDisplayAlias() {
        return displayAlias;
    }

    public void setDisplayAlias(String displayAlias) {
        this.displayAlias = displayAlias;
    }

    public String getPersonalDetails() {
        return personalDetails;
    }

    public void setPersonalDetails(String personalDetails) {
        this.personalDetails = personalDetails;
    }

    public Integer getAge() {
        return age;
    }

    public void setAge(Integer age) {
        this.age = age;
    }

    public String getEmotionalBackground() {
        return emotionalBackground;
    }

    public void setEmotionalBackground(String emotionalBackground) {
        this.emotionalBackground = emotionalBackground;
    }

    public String getInterestsAndSafeTopics() {
        return interestsAndSafeTopics;
    }

    public void setInterestsAndSafeTopics(String interestsAndSafeTopics) {
        this.interestsAndSafeTopics = interestsAndSafeTopics;
    }

    public String getLongTermGoals() {
        return longTermGoals;
    }

    public void setLongTermGoals(String longTermGoals) {
        this.longTermGoals = longTermGoals;
    }

    public String getTherapistNotes() {
        return therapistNotes;
    }

    public void setTherapistNotes(String therapistNotes) {
        this.therapistNotes = therapistNotes;
    }

    public List<String> getPreferredCharacterIds() {
        return preferredCharacterIds;
    }

    public void setPreferredCharacterIds(List<String> preferredCharacterIds) {
        this.preferredCharacterIds = preferredCharacterIds == null
                ? new ArrayList<>()
                : new ArrayList<>(preferredCharacterIds);
    }
}
