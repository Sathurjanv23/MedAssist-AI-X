package com.medassist.testsupport;

import com.medassist.health.model.HealthData;
import com.medassist.report.model.MedicalReport;
import com.medassist.user.model.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Synthetic Test Fixtures Verification")
class SyntheticTestFixturesTest {

    @Test
    @DisplayName("Produces isolated, unique synthetic patient and doctor fixtures with @example.com emails")
    void shouldProduceUniqueSyntheticUsers() {
        User patient = SyntheticTestFixtures.syntheticPatient("u-patient-1");
        User doctor = SyntheticTestFixtures.syntheticDoctor("u-doctor-1");

        assertThat(patient.getEmail()).endsWith("@example.com");
        assertThat(doctor.getEmail()).endsWith("@example.com");
        assertThat(patient.getEmail()).isNotEqualTo(doctor.getEmail());
        assertThat(patient.getRoles()).containsExactly("ROLE_USER");
        assertThat(doctor.getRoles()).containsExactly("ROLE_DOCTOR");
    }

    @Test
    @DisplayName("Produces consistent synthetic HealthData and MedicalReport fixtures")
    void shouldProduceConsistentDomainFixtures() {
        HealthData healthData = SyntheticTestFixtures.syntheticHealthData("u-patient-1");
        MedicalReport report = SyntheticTestFixtures.syntheticMedicalReport("rep-1", "u-patient-1");

        assertThat(healthData.getUserId()).isEqualTo("u-patient-1");
        assertThat(healthData.getHealthScore()).isBetween(0, 100);
        assertThat(report.getId()).isEqualTo("rep-1");
        assertThat(report.getUserId()).isEqualTo("u-patient-1");
        assertThat(report.getFileName()).startsWith("synthetic-");
    }
}
