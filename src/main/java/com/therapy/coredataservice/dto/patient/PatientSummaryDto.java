package com.therapy.coredataservice.dto.patient;

import com.therapy.coredataservice.entity.Patient;

import java.time.Instant;
import java.util.UUID;

/**
 * Contract 1.2 summary DTO returned by GET /api/v1/patients
 * (fields: id, displayAlias, age, lastSessionDate).
 */
public class PatientSummaryDto {

    private UUID id;
    private String displayAlias;
    private Integer age;
    private Instant lastSessionDate;

    public PatientSummaryDto() {
    }

    public PatientSummaryDto(UUID id, String displayAlias, Integer age, Instant lastSessionDate) {
        this.id = id;
        this.displayAlias = displayAlias;
        this.age = age;
        this.lastSessionDate = lastSessionDate;
    }

    public static PatientSummaryDto from(Patient patient, Instant lastSessionDate) {
        return new PatientSummaryDto(
                patient.getId(),
                patient.getDisplayAlias(),
                patient.getAge(),
                lastSessionDate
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

    public Integer getAge() {
        return age;
    }

    public void setAge(Integer age) {
        this.age = age;
    }

    public Instant getLastSessionDate() {
        return lastSessionDate;
    }

    public void setLastSessionDate(Instant lastSessionDate) {
        this.lastSessionDate = lastSessionDate;
    }
}
