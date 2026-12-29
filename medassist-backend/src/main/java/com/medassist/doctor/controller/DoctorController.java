package com.medassist.doctor.controller;

import com.medassist.common.response.ApiResponse;
import com.medassist.doctor.model.Consultation;
import com.medassist.doctor.model.Doctor;
import com.medassist.doctor.service.DoctorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/doctor")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer Authentication")
@Tag(name = "Doctor Portal", description = "Doctor profile and patient management")
public class DoctorController {

    private final DoctorService doctorService;

    @PostMapping("/profile")
    @Operation(summary = "Create or update doctor profile")
    @PreAuthorize("hasAnyRole('DOCTOR', 'ADMIN')")
    public ResponseEntity<ApiResponse<Doctor>> upsertDoctorProfile(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestBody Doctor doctorProfile) {
        DoctorService.UpsertDoctorResult result = doctorService.upsertDoctorProfile(
                userDetails.getUsername(), doctorProfile);
        return ResponseEntity.status(result.created() ? HttpStatus.CREATED : HttpStatus.OK)
                .body(ApiResponse.success("Doctor profile saved", result.doctor()));
    }

    @GetMapping("/profile")
    @Operation(summary = "Get doctor profile")
    @PreAuthorize("hasAnyRole('DOCTOR', 'ADMIN')")
    public ResponseEntity<ApiResponse<Doctor>> getDoctorProfile(
            @AuthenticationPrincipal UserDetails userDetails) {
        Doctor doctor = doctorService.getDoctorProfile(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success(doctor));
    }

    @GetMapping("/consultations")
    @Operation(summary = "Get doctor's consultations")
    @PreAuthorize("hasAnyRole('DOCTOR', 'ADMIN')")
    public ResponseEntity<ApiResponse<Page<Consultation>>> getConsultations(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Page<Consultation> consultations = doctorService.getConsultations(
                userDetails.getUsername(),
                PageRequest.of(page, size, Sort.by("scheduledAt").descending()));
        return ResponseEntity.ok(ApiResponse.success(consultations));
    }

    @PostMapping("/consultation")
    @Operation(summary = "Create a new consultation record")
    @PreAuthorize("hasAnyRole('DOCTOR', 'ADMIN')")
    public ResponseEntity<ApiResponse<Consultation>> createConsultation(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestBody Consultation consultation) {
        Consultation saved = doctorService.createConsultation(userDetails.getUsername(), consultation);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Consultation created", saved));
    }
}
