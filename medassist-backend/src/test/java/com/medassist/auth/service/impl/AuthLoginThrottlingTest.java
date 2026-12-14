package com.medassist.auth.service.impl;

import com.medassist.auth.dto.request.LoginRequest;
import com.medassist.auth.service.LoginAttemptService;
import com.medassist.common.exception.UnauthorizedException;
import com.medassist.security.JwtTokenProvider;
import com.medassist.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthLoginThrottlingTest {

    @Test
    void login_recordsFailuresAndBlocksAfterThreshold() {
        AuthenticationManager authManager = mock(AuthenticationManager.class);
        when(authManager.authenticate(any())).thenThrow(new BadCredentialsException("Bad credentials"));

        LoginAttemptService attemptService = new LoginAttemptService();
        AuthServiceImpl service = new AuthServiceImpl(
                mock(UserRepository.class), mock(PasswordEncoder.class), mock(JwtTokenProvider.class), authManager);
        service.setLoginAttemptService(attemptService);

        LoginRequest req = new LoginRequest("locked@example.com", "wrong-pass");
        for (int i = 0; i < 5; i++) {
            assertThrows(BadCredentialsException.class, () -> service.login(req));
        }

        assertTrue(attemptService.isBlocked("locked@example.com"));
        assertThrows(UnauthorizedException.class, () -> service.login(req));
    }
}
