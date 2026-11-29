package com.therapy.coredataservice.service;

import com.therapy.coredataservice.dto.patient.PatientCreateUpdateDto;
import com.therapy.coredataservice.dto.patient.PatientResponseDto;
import com.therapy.coredataservice.dto.patient.PatientSummaryDto;
import com.therapy.coredataservice.entity.Patient;
import com.therapy.coredataservice.exception.ForbiddenAccessException;
import com.therapy.coredataservice.exception.ResourceNotFoundException;
import com.therapy.coredataservice.repository.PatientRepository;
import com.therapy.coredataservice.repository.TherapySessionRepository;
import com.therapy.coredataservice.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Business logic for Contract 1.2 (Patient CRUD for Team 1 Therapist Back Office).
 * Enforces strict tenant isolation via SecurityUtils.getCurrentTherapistId() and records audit logs.
 */
@Service
public class PatientService {

    public static final String RESOURCE_TYPE_PATIENT = "PATIENT";
    public static final String ACTION_LIST_PATIENTS = "LIST_PATIENTS";
    public static final String ACTION_CREATE_PATIENT = "CREATE_PATIENT";
    public static final String ACTION_READ_PATIENT = "READ_PATIENT";
    public static final String ACTION_UPDATE_PATIENT = "UPDATE_PATIENT";

    private final PatientRepository patientRepository;
    private final TherapySessionRepository therapySessionRepository;
    private final AuditLogService auditLogService;

    public PatientService(
            PatientRepository patientRepository,
            TherapySessionRepository therapySessionRepository,
            AuditLogService auditLogService
    ) {
        this.patientRepository = patientRepository;
        this.therapySessionRepository = therapySessionRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public List<PatientSummaryDto> listPatients() {
        UUID therapistId = SecurityUtils.getCurrentTherapistId();

        List<PatientSummaryDto> summaries = patientRepository
                .findAllByTherapistIdOrderByCreatedAtDesc(therapistId)
                .stream()
                .map(patient -> PatientSummaryDto.from(patient, resolveLastSessionDate(patient.getId(), therapistId)))
                .toList();

        auditLogService.logAction(therapistId, ACTION_LIST_PATIENTS, RESOURCE_TYPE_PATIENT, null);
        return summaries;
    }

    @Transactional
    public PatientResponseDto createPatient(PatientCreateUpdateDto request) {
        UUID therapistId = SecurityUtils.getCurrentTherapistId();

        Patient patient = new Patient();
        patient.setTherapistId(therapistId);
        applyDtoFields(patient, request);

        Patient saved = patientRepository.save(patient);
        auditLogService.logAction(
                therapistId,
                ACTION_CREATE_PATIENT,
                RESOURCE_TYPE_PATIENT,
                saved.getId() != null ? saved.getId().toString() : null
        );
        return PatientResponseDto.from(saved);
    }

    @Transactional
    public PatientResponseDto getPatientById(UUID patientId) {
        UUID therapistId = SecurityUtils.getCurrentTherapistId();
        Patient patient = findOwnedPatientOrThrow(patientId, therapistId);

        auditLogService.logAction(
                therapistId,
                ACTION_READ_PATIENT,
                RESOURCE_TYPE_PATIENT,
                patient.getId().toString()
        );
        return PatientResponseDto.from(patient);
    }

    @Transactional
    public PatientResponseDto updatePatient(UUID patientId, PatientCreateUpdateDto request) {
        UUID therapistId = SecurityUtils.getCurrentTherapistId();
        Patient patient = findOwnedPatientOrThrow(patientId, therapistId);

        applyDtoFields(patient, request);
        Patient saved = patientRepository.save(patient);

        auditLogService.logAction(
                therapistId,
                ACTION_UPDATE_PATIENT,
                RESOURCE_TYPE_PATIENT,
                saved.getId().toString()
        );
        return PatientResponseDto.from(saved);
    }

    private Patient findOwnedPatientOrThrow(UUID patientId, UUID therapistId) {
        return patientRepository.findByIdAndTherapistId(patientId, therapistId)
                .orElseGet(() -> {
                    if (patientRepository.existsById(patientId)) {
                        throw new ForbiddenAccessException("Access denied to patient: " + patientId);
                    }
                    throw new ResourceNotFoundException("Patient not found: " + patientId);
                });
    }

    private Instant resolveLastSessionDate(UUID patientId, UUID therapistId) {
        if (patientId == null) {
            return null;
        }
        return therapySessionRepository
                .findAllByPatientIdAndTherapistIdOrderByStartedAtDesc(patientId, therapistId)
                .stream()
                .map(session -> session.getStartedAt() != null ? session.getStartedAt() : session.getEndedAt())
                .filter(Objects::nonNull)
                .max(Comparator.naturalOrder())
                .orElse(null);
    }

    private void applyDtoFields(Patient patient, PatientCreateUpdateDto dto) {
        patient.setDisplayAlias(dto.getDisplayAlias());
        patient.setPersonalDetails(dto.getPersonalDetails());
        patient.setAge(dto.getAge());
        patient.setEmotionalBackground(dto.getEmotionalBackground());
        patient.setInterestsAndSafeTopics(dto.getInterestsAndSafeTopics());
        patient.setLongTermGoals(dto.getLongTermGoals());
        patient.setTherapistNotes(dto.getTherapistNotes());
        patient.setPreferredCharacterIds(dto.getPreferredCharacterIds());
    }
}
