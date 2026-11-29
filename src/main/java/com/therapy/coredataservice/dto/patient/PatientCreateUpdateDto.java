package com.therapy.coredataservice.dto.patient;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Contract 1.2 request DTO for creating and updating a patient card.
 * Does not include therapistId; therapist ownership is strictly derived from the authenticated JWT.
 */
public class PatientCreateUpdateDto {

    @NotBlank(message = "displayAlias is required")
    private String displayAlias;

    private String personalDetails;

    @NotNull(message = "age is required")
    @Min(value = 0, message = "age must be non-negative")
    @Max(value = 120, message = "age must be at most 120")
    private Integer age;

    private String emotionalBackground;

    private String interestsAndSafeTopics;

    private String longTermGoals;

    private String therapistNotes;

    private List<String> preferredCharacterIds;

    public PatientCreateUpdateDto() {
    }

    public PatientCreateUpdateDto(
            String displayAlias,
            String personalDetails,
            Integer age,
            String emotionalBackground,
            String interestsAndSafeTopics,
            String longTermGoals,
            String therapistNotes,
            List<String> preferredCharacterIds
    ) {
        this.displayAlias = displayAlias;
        this.personalDetails = personalDetails;
        this.age = age;
        this.emotionalBackground = emotionalBackground;
        this.interestsAndSafeTopics = interestsAndSafeTopics;
        this.longTermGoals = longTermGoals;
        this.therapistNotes = therapistNotes;
        this.preferredCharacterIds = preferredCharacterIds == null
                ? null
                : new ArrayList<>(preferredCharacterIds);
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
                ? null
                : new ArrayList<>(preferredCharacterIds);
    }
}
