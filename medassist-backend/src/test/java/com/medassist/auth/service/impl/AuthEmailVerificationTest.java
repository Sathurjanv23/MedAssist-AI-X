package com.medassist.auth.service.impl;

import com.medassist.auth.model.EmailVerificationToken;
import com.medassist.auth.repository.EmailVerificationTokenRepository;
import com.medassist.common.exception.BadRequestException;
import com.medassist.security.JwtTokenProvider;
import com.medassist.user.model.User;
import com.medassist.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthEmailVerificationTest {

    @Test
    void verifyEmail_validTokenMarksUserVerifiedAndEnforcesSingleUse() {
        UserRepository userRepo = mock(UserRepository.class);
        EmailVerificationTokenRepository tokenRepo = mock(EmailVerificationTokenRepository.class);

        AuthServiceImpl service = new AuthServiceImpl(
                userRepo, mock(PasswordEncoder.class), mock(JwtTokenProvider.class), mock(AuthenticationManager.class));
        service.setEmailVerificationTokenRepository(tokenRepo);

        String rawToken = "verify-token-123";
        EmailVerificationToken stored = EmailVerificationToken.builder()
                .id("v1")
                .tokenHash(AuthServiceImpl.sha256Hex(rawToken))
                .userId("u1")
                .expiresAt(Instant.now().plusSeconds(600))
                .used(false)
                .build();
        User user = User.builder().id("u1").email("user@example.com").emailVerified(false).build();

        when(tokenRepo.findByTokenHash(stored.getTokenHash())).thenReturn(Optional.of(stored));
        when(userRepo.findById("u1")).thenReturn(Optional.of(user));

        service.verifyEmail(rawToken);

        assertTrue(user.isEmailVerified());
        assertTrue(stored.isUsed());
        verify(userRepo).save(user);
        verify(tokenRepo).save(stored);

        assertThrows(BadRequestException.class, () -> service.verifyEmail(rawToken));
    }

    @Test
    void verifyEmail_expiredOrUnknownTokenThrowsBadRequest() {
        EmailVerificationTokenRepository tokenRepo = mock(EmailVerificationTokenRepository.class);
        AuthServiceImpl service = new AuthServiceImpl(
                mock(UserRepository.class), mock(PasswordEncoder.class), mock(JwtTokenProvider.class), mock(AuthenticationManager.class));
        service.setEmailVerificationTokenRepository(tokenRepo);

        String expiredToken = "expired-verify";
        EmailVerificationToken expired = EmailVerificationToken.builder()
                .tokenHash(AuthServiceImpl.sha256Hex(expiredToken))
                .userId("u1")
                .expiresAt(Instant.now().minusSeconds(60))
                .used(false)
                .build();
        when(tokenRepo.findByTokenHash(expired.getTokenHash())).thenReturn(Optional.of(expired));
        when(tokenRepo.findByTokenHash(AuthServiceImpl.sha256Hex("unknown"))).thenReturn(Optional.empty());

        assertThrows(BadRequestException.class, () -> service.verifyEmail(expiredToken));
        assertThrows(BadRequestException.class, () -> service.verifyEmail("unknown"));
    }
}
