package com.therapy.coredataservice.service;

import com.therapy.coredataservice.dto.patient.PatientCreateUpdateDto;
import com.therapy.coredataservice.dto.patient.PatientResponseDto;
import com.therapy.coredataservice.dto.patient.PatientSummaryDto;
import com.therapy.coredataservice.entity.Patient;
import com.therapy.coredataservice.entity.TherapySession;
import com.therapy.coredataservice.exception.ForbiddenAccessException;
import com.therapy.coredataservice.exception.ResourceNotFoundException;
import com.therapy.coredataservice.repository.PatientRepository;
import com.therapy.coredataservice.repository.TherapySessionRepository;
import com.therapy.coredataservice.security.JwtService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PatientServiceTest {

    @Mock
    private PatientRepository patientRepository;

    @Mock
    private TherapySessionRepository therapySessionRepository;

    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private PatientService patientService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createPatientUsesAuthenticatedTherapistIdAndWritesAuditLog() {
        UUID therapistId = UUID.randomUUID();
        UUID savedId = UUID.randomUUID();
        authenticateAs(therapistId);

        PatientCreateUpdateDto dto = new PatientCreateUpdateDto(
                "נועם",
                "נועם כהן, כיתה ג'",
                8,
                "חרדה חברתית",
                "חלל, לגו, כלבים",
                "חיזוק מסוגלות חברתית",
                "מגיב מצוין להומור עדין",
                List.of("char_astro", "char_rex")
        );

        when(patientRepository.save(any(Patient.class))).thenAnswer(inv -> {
            Patient p = inv.getArgument(0);
            p.setId(savedId);
            return p;
        });

        PatientResponseDto response = patientService.createPatient(dto);

        ArgumentCaptor<Patient> captor = ArgumentCaptor.forClass(Patient.class);
        verify(patientRepository).save(captor.capture());
        Patient persisted = captor.getValue();
        assertThat(persisted.getTherapistId()).isEqualTo(therapistId);
        assertThat(persisted.getDisplayAlias()).isEqualTo("נועם");
        assertThat(persisted.getAge()).isEqualTo(8);
        assertThat(persisted.getPreferredCharacterIds()).containsExactly("char_astro", "char_rex");

        assertThat(response.getId()).isEqualTo(savedId);
        assertThat(response.getDisplayAlias()).isEqualTo("נועם");
        assertThat(response.getPersonalDetails()).isEqualTo("נועם כהן, כיתה ג'");
        assertThat(response.getTherapistNotes()).isEqualTo("מגיב מצוין להומור עדין");

        verify(auditLogService).logAction(
                therapistId,
                PatientService.ACTION_CREATE_PATIENT,
                PatientService.RESOURCE_TYPE_PATIENT,
                savedId.toString()
        );
    }

    @Test
    void listPatientsReturnsSummariesWithLatestNonNullSessionDateAndLogsAction() {
        UUID therapistId = UUID.randomUUID();
        UUID patientId = UUID.randomUUID();
        authenticateAs(therapistId);

        Patient patient = new Patient();
        patient.setId(patientId);
        patient.setTherapistId(therapistId);
        patient.setDisplayAlias("נועם");
        patient.setAge(8);

        TherapySession unstartedSession = new TherapySession();
        unstartedSession.setStartedAt(null);

        Instant latestStartedAt = Instant.parse("2026-11-15T14:30:00Z");
        TherapySession completedSession = new TherapySession();
        completedSession.setStartedAt(latestStartedAt);

        TherapySession olderSession = new TherapySession();
        olderSession.setStartedAt(Instant.parse("2026-11-01T10:00:00Z"));

        when(patientRepository.findAllByTherapistIdOrderByCreatedAtDesc(therapistId))
                .thenReturn(List.of(patient));
        when(therapySessionRepository.findAllByPatientIdAndTherapistIdOrderByStartedAtDesc(patientId, therapistId))
                .thenReturn(List.of(unstartedSession, completedSession, olderSession));

        List<PatientSummaryDto> summaries = patientService.listPatients();

        assertThat(summaries).hasSize(1);
        assertThat(summaries.get(0).getId()).isEqualTo(patientId);
        assertThat(summaries.get(0).getDisplayAlias()).isEqualTo("נועם");
        assertThat(summaries.get(0).getAge()).isEqualTo(8);
        assertThat(summaries.get(0).getLastSessionDate()).isEqualTo(latestStartedAt);

        verify(auditLogService).logAction(
                therapistId,
                PatientService.ACTION_LIST_PATIENTS,
                PatientService.RESOURCE_TYPE_PATIENT,
                null
        );
    }

    @Test
    void getPatientByIdThrowsForbiddenWhenPatientBelongsToAnotherTherapist() {
        UUID therapistId = UUID.randomUUID();
        UUID otherTherapistsPatientId = UUID.randomUUID();
        authenticateAs(therapistId);

        when(patientRepository.findByIdAndTherapistId(otherTherapistsPatientId, therapistId))
                .thenReturn(Optional.empty());
        when(patientRepository.existsById(otherTherapistsPatientId)).thenReturn(true);

        assertThatThrownBy(() -> patientService.getPatientById(otherTherapistsPatientId))
                .isInstanceOf(ForbiddenAccessException.class);

        verify(auditLogService, never()).logAction(any(), any(), any(), any());
    }

    @Test
    void getPatientByIdThrowsNotFoundWhenPatientDoesNotExist() {
        UUID therapistId = UUID.randomUUID();
        UUID missingId = UUID.randomUUID();
        authenticateAs(therapistId);

        when(patientRepository.findByIdAndTherapistId(missingId, therapistId))
                .thenReturn(Optional.empty());
        when(patientRepository.existsById(missingId)).thenReturn(false);

        assertThatThrownBy(() -> patientService.getPatientById(missingId))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(auditLogService, never()).logAction(any(), any(), any(), any());
    }

    @Test
    void updatePatientPreservesOwnerAndWritesAuditLog() {
        UUID therapistId = UUID.randomUUID();
        UUID patientId = UUID.randomUUID();
        authenticateAs(therapistId);

        Patient existing = new Patient();
        existing.setId(patientId);
        existing.setTherapistId(therapistId);
        existing.setDisplayAlias("נועם");
        existing.setAge(8);

        PatientCreateUpdateDto updateDto = new PatientCreateUpdateDto(
                "נועם",
                "פרטים מעודכנים",
                9,
                "רקע מעודכן",
                "לגו וחלל",
                "מטרות חדשות",
                "הערת מטפל חדשה",
                List.of("char_astro")
        );

        when(patientRepository.findByIdAndTherapistId(patientId, therapistId))
                .thenReturn(Optional.of(existing));
        when(patientRepository.save(any(Patient.class))).thenAnswer(inv -> inv.getArgument(0));

        PatientResponseDto updated = patientService.updatePatient(patientId, updateDto);

        assertThat(updated.getId()).isEqualTo(patientId);
        assertThat(updated.getAge()).isEqualTo(9);
        assertThat(updated.getTherapistNotes()).isEqualTo("הערת מטפל חדשה");
        assertThat(existing.getTherapistId()).isEqualTo(therapistId);

        verify(auditLogService).logAction(
                therapistId,
                PatientService.ACTION_UPDATE_PATIENT,
                PatientService.RESOURCE_TYPE_PATIENT,
                patientId.toString()
        );
    }

    @Test
    void unauthenticatedCallThrowsForbidden() {
        SecurityContextHolder.clearContext();

        assertThatThrownBy(() -> patientService.listPatients())
                .isInstanceOf(ForbiddenAccessException.class);
    }

    private static void authenticateAs(UUID therapistId) {
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                therapistId,
                null,
                List.of(new SimpleGrantedAuthority(JwtService.ROLE_THERAPIST))
        );
        SecurityContextHolder.getContext().setAuthentication(auth);
    }
}
