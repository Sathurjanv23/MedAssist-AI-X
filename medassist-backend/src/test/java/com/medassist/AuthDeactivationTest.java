package com.medassist;

import com.medassist.auth.dto.request.RefreshTokenRequest;
import com.medassist.auth.service.impl.AuthServiceImpl;
import com.medassist.common.exception.UnauthorizedException;
import com.medassist.security.JwtTokenProvider;
import com.medassist.user.model.User;
import com.medassist.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthDeactivationTest {

    @Test
    void refreshToken_rejectsDeactivatedAccount() {
        UserRepository userRepo = mock(UserRepository.class);
        JwtTokenProvider jwtProvider = mock(JwtTokenProvider.class);
        AuthServiceImpl service = new AuthServiceImpl(
                userRepo, mock(PasswordEncoder.class), jwtProvider, mock(AuthenticationManager.class));

        User deactivated = User.builder()
                .id("user-002")
                .email("deactivated@example.com")
                .active(false)
                .refreshToken("valid-refresh")
                .build();
        when(jwtProvider.validateRefreshToken("valid-refresh")).thenReturn(true);
        when(jwtProvider.getEmailFromToken("valid-refresh")).thenReturn("deactivated@example.com");
        when(userRepo.findByEmail("deactivated@example.com")).thenReturn(Optional.of(deactivated));

        assertThrows(UnauthorizedException.class,
                () -> service.refreshToken(new RefreshTokenRequest("valid-refresh")));
    }
}
