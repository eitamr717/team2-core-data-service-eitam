package com.therapy.coredataservice.controller;

import com.therapy.coredataservice.dto.patient.PatientCreateUpdateDto;
import com.therapy.coredataservice.dto.patient.PatientResponseDto;
import com.therapy.coredataservice.dto.patient.PatientSummaryDto;
import com.therapy.coredataservice.service.PatientService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/patients")
@Tag(name = "Contract 1: Patients CRUD (Team 1)")
@SecurityRequirement(name = "bearerAuth")
public class PatientController {

    private final PatientService patientService;

    public PatientController(PatientService patientService) {
        this.patientService = patientService;
    }

    @GetMapping
    @Operation(summary = "List all patients belonging to the authenticated therapist")
    public ResponseEntity<List<PatientSummaryDto>> listPatients() {
        return ResponseEntity.ok(patientService.listPatients());
    }

    @PostMapping
    @Operation(summary = "Create a new encrypted patient record")
    public ResponseEntity<PatientResponseDto> createPatient(@Valid @RequestBody PatientCreateUpdateDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(patientService.createPatient(request));
    }

    @GetMapping("/{patientId}")
    @Operation(summary = "Get full patient card by ID")
    public ResponseEntity<PatientResponseDto> getPatient(@PathVariable UUID patientId) {
        return ResponseEntity.ok(patientService.getPatientById(patientId));
    }

    @PutMapping("/{patientId}")
    @Operation(summary = "Update patient card and ongoing therapist notes")
    public ResponseEntity<PatientResponseDto> updatePatient(
            @PathVariable UUID patientId,
            @Valid @RequestBody PatientCreateUpdateDto request
    ) {
        return ResponseEntity.ok(patientService.updatePatient(patientId, request));
    }
}
