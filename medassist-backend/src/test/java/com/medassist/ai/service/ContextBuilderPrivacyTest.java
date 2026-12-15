package com.medassist.ai.service;

import com.medassist.health.repository.HealthDataRepository;
import com.medassist.user.model.MedicalProfile;
import com.medassist.user.model.User;
import com.medassist.user.repository.MedicalProfileRepository;
import com.medassist.user.repository.UserRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ContextBuilderPrivacyTest {

    @Test
    void buildUserContextExcludesContactPiiAndIncludesClinicalContext() {
        UserRepository userRepository = mock(UserRepository.class);
        MedicalProfileRepository profileRepository = mock(MedicalProfileRepository.class);
        HealthDataRepository healthDataRepository = mock(HealthDataRepository.class);

        User user = User.builder()
                .id("user-1")
                .firstName("Jane")
                .lastName("Doe")
                .email("jane.secret@example.com")
                .phoneNumber("+1-555-0199")
                .bloodGroup("O+")
                .build();

        MedicalProfile profile = MedicalProfile.builder()
                .userId("user-1")
                .allergies(List.of("Penicillin"))
                .chronicDiseases(List.of("Asthma"))
                .build();

        when(userRepository.findById("user-1")).thenReturn(Optional.of(user));
        when(profileRepository.findByUserId("user-1")).thenReturn(Optional.of(profile));

        ContextBuilder builder = new ContextBuilder(userRepository, profileRepository, healthDataRepository);
        String ctx = builder.buildUserContext("user-1");

        assertFalse(ctx.contains("jane.secret@example.com"));
        assertFalse(ctx.contains("+1-555-0199"));
        assertTrue(ctx.contains("O+"));
        assertTrue(ctx.contains("Penicillin"));
        assertTrue(ctx.contains("Asthma"));
    }
}
