package com.medassist.doctor.service;

import com.medassist.common.exception.ResourceNotFoundException;
import com.medassist.doctor.model.Consultation;
import com.medassist.doctor.model.Doctor;
import com.medassist.doctor.repository.ConsultationRepository;
import com.medassist.doctor.repository.DoctorRepository;
import com.medassist.user.dto.response.UserResponse;
import com.medassist.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

/**
 * Application service encapsulating doctor profile and consultation workflows.
 */
@Service
@RequiredArgsConstructor
public class DoctorService {

    private final DoctorRepository doctorRepository;
    private final ConsultationRepository consultationRepository;
    private final UserService userService;

    public record UpsertDoctorResult(Doctor doctor, boolean created) {}

    public UpsertDoctorResult upsertDoctorProfile(String email, Doctor doctorProfile) {
        UserResponse user = userService.getCurrentUser(email);
        doctorProfile.setUserId(user.getId());

        Doctor existing = doctorRepository.findByUserId(user.getId()).orElse(null);
        boolean created = existing == null;
        if (!created) {
            doctorProfile.setId(existing.getId());
        }

        Doctor saved = doctorRepository.save(doctorProfile);
        return new UpsertDoctorResult(saved, created);
    }

    public Doctor getDoctorProfile(String email) {
        UserResponse user = userService.getCurrentUser(email);
        return doctorRepository.findByUserId(user.getId()).orElse(null);
    }

    public Page<Consultation> getConsultations(String email, Pageable pageable) {
        Doctor doctor = requireDoctorByEmail(email);
        return consultationRepository.findByDoctorIdOrderByScheduledAtDesc(doctor.getId(), pageable);
    }

    public Consultation createConsultation(String email, Consultation consultation) {
        Doctor doctor = requireDoctorByEmail(email);
        consultation.setDoctorId(doctor.getId());
        return consultationRepository.save(consultation);
    }

    private Doctor requireDoctorByEmail(String email) {
        UserResponse user = userService.getCurrentUser(email);
        return doctorRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Doctor profile", "userId", user.getId()));
    }
}
