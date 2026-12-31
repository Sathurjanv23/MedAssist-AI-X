package com.medassist.testsupport;

import com.medassist.health.model.HealthData;
import com.medassist.report.model.MedicalReport;
import com.medassist.user.model.User;

import java.util.List;
import java.util.UUID;

/**
 * Shared synthetic test data factory for backend unit and integration tests.
 * Uses strictly synthetic identifiers and RFC 2606 @example.com emails — never real patient data.
 */
public final class SyntheticTestFixtures {

    private SyntheticTestFixtures() {}

    public static String syntheticEmail(String prefix) {
        return prefix + "-" + UUID.randomUUID() + "@example.com";
    }

    public static User syntheticPatient(String userId) {
        return User.builder()
                .id(userId)
                .firstName("Synthetic")
                .lastName("Patient")
                .email(syntheticEmail("patient"))
                .password("$2a$10$syntheticBcryptPlaceholderHashForUnitTestsOnly000000000")
                .roles(List.of("ROLE_USER"))
                .active(true)
                .emailVerified(true)
                .build();
    }

    public static User syntheticDoctor(String userId) {
        return User.builder()
                .id(userId)
                .firstName("Synthetic")
                .lastName("Clinician")
                .email(syntheticEmail("doctor"))
                .password("$2a$10$syntheticBcryptPlaceholderHashForUnitTestsOnly000000000")
                .roles(List.of("ROLE_DOCTOR"))
                .active(true)
                .emailVerified(true)
                .build();
    }

    public static HealthData syntheticHealthData(String userId) {
        return HealthData.builder()
                .userId(userId)
                .healthScore(78)
                .riskLevel("LOW")
                .build();
    }

    public static MedicalReport syntheticMedicalReport(String reportId, String userId) {
        return MedicalReport.builder()
                .id(reportId)
                .userId(userId)
                .fileName("synthetic-lab-report.pdf")
                .fileType("application/pdf")
                .reportType("LAB_REPORT")
                .build();
    }
}
