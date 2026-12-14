package com.medassist.auth.service.impl;

import com.medassist.auth.dto.request.LoginRequest;
import com.medassist.auth.dto.request.RefreshTokenRequest;
import com.medassist.auth.dto.request.RegisterRequest;
import com.medassist.auth.dto.response.AuthResponse;
import com.medassist.user.dto.response.UserResponse;
import com.medassist.common.exception.BadRequestException;
import com.medassist.common.exception.ConflictException;
import com.medassist.common.exception.ResourceNotFoundException;
import com.medassist.common.exception.UnauthorizedException;
import com.medassist.user.model.User;
import com.medassist.user.repository.UserRepository;
import com.medassist.security.JwtTokenProvider;
import com.medassist.auth.model.EmailVerificationToken;
import com.medassist.auth.model.PasswordResetToken;
import com.medassist.auth.repository.EmailVerificationTokenRepository;
import com.medassist.auth.repository.PasswordResetTokenRepository;
import com.medassist.auth.service.AuthService;
import com.medassist.auth.service.LoginAttemptService;
import com.medassist.notification.email.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.List;

/**
 * Authentication service implementation — handles registration, login, and token refresh.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final AuthenticationManager authenticationManager;
    private PasswordResetTokenRepository passwordResetTokenRepository;
    private EmailVerificationTokenRepository emailVerificationTokenRepository;
    private EmailService emailService;
    private LoginAttemptService loginAttemptService;

    @Autowired(required = false)
    void setLoginAttemptService(LoginAttemptService loginAttemptService) {
        this.loginAttemptService = loginAttemptService;
    }

    @Autowired(required = false)
    void setEmailVerificationTokenRepository(EmailVerificationTokenRepository emailVerificationTokenRepository) {
        this.emailVerificationTokenRepository = emailVerificationTokenRepository;
    }

    @Autowired(required = false)
    void setPasswordResetTokenRepository(PasswordResetTokenRepository passwordResetTokenRepository) {
        this.passwordResetTokenRepository = passwordResetTokenRepository;
    }

    @Autowired(required = false)
    void setEmailService(EmailService emailService) {
        this.emailService = emailService;
    }

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        // Check duplicate email
        if (userRepository.existsByEmail(request.getEmail().toLowerCase())) {
            throw new ConflictException("An account with this email already exists");
        }

        // Check duplicate phone (if provided)
        if (request.getPhoneNumber() != null &&
            userRepository.existsByPhoneNumber(request.getPhoneNumber())) {
            throw new ConflictException("An account with this phone number already exists");
        }

        User user = User.builder()
                .firstName(request.getFirstName().trim())
                .lastName(request.getLastName().trim())
                .email(request.getEmail().toLowerCase().trim())
                .password(passwordEncoder.encode(request.getPassword()))
                .phoneNumber(request.getPhoneNumber())
                .dateOfBirth(request.getDateOfBirth())
                .gender(request.getGender())
                .bloodGroup(request.getBloodGroup())
                .languagePreference(request.getLanguagePreference() != null
                        ? request.getLanguagePreference() : "en")
                .roles(List.of("ROLE_USER"))
                .active(true)
                .emailVerified(false)
                .build();

        user = userRepository.save(user);
        log.info("New user registered: {} (id={})", user.getEmail(), user.getId());

        String accessToken = jwtTokenProvider.generateAccessToken(user);
        String refreshToken = jwtTokenProvider.generateRefreshToken(user);

        user.setRefreshToken(refreshToken);
        user.setLastLogin(LocalDateTime.now());
        userRepository.save(user);

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(jwtTokenProvider.getAccessTokenExpirationMs() / 1000)
                .user(mapToUserResponse(user))
                .build();
    }

    @Override
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        if (loginAttemptService != null && loginAttemptService.isBlocked(normalizedEmail)) {
            throw new UnauthorizedException("Too many failed login attempts. Please try again later.");
        }
        // Authenticate via Spring Security (verifies password + active status)
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            normalizedEmail,
                            request.getPassword()));
        } catch (AuthenticationException ex) {
            if (loginAttemptService != null) {
                loginAttemptService.recordFailure(normalizedEmail);
            }
            throw ex;
        }
        if (loginAttemptService != null) {
            loginAttemptService.reset(normalizedEmail);
        }

        User user = userRepository.findByEmail(request.getEmail().toLowerCase())
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", request.getEmail()));

        if (!user.isActive()) {
            throw new UnauthorizedException("Your account has been deactivated. Please contact support.");
        }

        String accessToken = jwtTokenProvider.generateAccessToken(user);
        String refreshToken = jwtTokenProvider.generateRefreshToken(user);

        user.setRefreshToken(refreshToken);
        user.setLastLogin(LocalDateTime.now());
        userRepository.save(user);

        log.info("User logged in: {} (id={})", user.getEmail(), user.getId());

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(jwtTokenProvider.getAccessTokenExpirationMs() / 1000)
                .user(mapToUserResponse(user))
                .build();
    }

    @Override
    public AuthResponse refreshToken(RefreshTokenRequest request) {
        String refreshToken = request.getRefreshToken();

        if (!jwtTokenProvider.validateRefreshToken(refreshToken)) {
            throw new UnauthorizedException("Invalid or expired refresh token");
        }

        String email = jwtTokenProvider.getEmailFromToken(refreshToken);
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UnauthorizedException("User not found"));

        // Validate stored refresh token matches (rotation security)
        if (!refreshToken.equals(user.getRefreshToken())) {
            throw new UnauthorizedException("Refresh token has been revoked");
        }
        if (!user.isActive()) {
            throw new UnauthorizedException("Account is deactivated");
        }

        String newAccessToken = jwtTokenProvider.generateAccessToken(user);
        String newRefreshToken = jwtTokenProvider.generateRefreshToken(user);

        user.setRefreshToken(newRefreshToken);
        userRepository.save(user);

        return AuthResponse.builder()
                .accessToken(newAccessToken)
                .refreshToken(newRefreshToken)
                .tokenType("Bearer")
                .expiresIn(jwtTokenProvider.getAccessTokenExpirationMs() / 1000)
                .user(mapToUserResponse(user))
                .build();
    }

    @Override
    public void logout(String userId) {
        userRepository.findById(userId).ifPresent(user -> {
            user.setRefreshToken(null);
            userRepository.save(user);
            log.info("User logged out: {}", user.getEmail());
        });
    }

    @Override
    public void initiatePasswordReset(String email) {
        if (email == null || email.isBlank() || passwordResetTokenRepository == null) {
            return;
        }
        String normalizedEmail = email.trim().toLowerCase();
        userRepository.findByEmail(normalizedEmail).ifPresent(user -> {
            byte[] bytes = new byte[32];
            new SecureRandom().nextBytes(bytes);
            String rawToken = HexFormat.of().formatHex(bytes);
            PasswordResetToken resetToken = PasswordResetToken.builder()
                    .tokenHash(sha256Hex(rawToken))
                    .userId(user.getId())
                    .expiresAt(Instant.now().plusSeconds(1800))
                    .used(false)
                    .build();
            passwordResetTokenRepository.save(resetToken);
            if (emailService != null) {
                emailService.sendPasswordResetEmail(user.getEmail(), user.getFirstName(), rawToken);
            }
            log.info("Password reset token generated for userId={}", user.getId());
        });
    }

    @Override
    public void resetPassword(String token, String newPassword) {
        if (token == null || token.isBlank()) {
            throw new BadRequestException("Invalid or expired password reset token");
        }
        if (newPassword == null || newPassword.length() < 8) {
            throw new BadRequestException("Password must be at least 8 characters");
        }
        if (passwordResetTokenRepository == null) {
            throw new BadRequestException("Password reset is unavailable");
        }
        PasswordResetToken resetToken = passwordResetTokenRepository.findByTokenHash(sha256Hex(token.trim()))
                .orElseThrow(() -> new BadRequestException("Invalid or expired password reset token"));
        if (resetToken.isUsed() || resetToken.getExpiresAt() == null || resetToken.getExpiresAt().isBefore(Instant.now())) {
            throw new BadRequestException("Invalid or expired password reset token");
        }
        User user = userRepository.findById(resetToken.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", resetToken.getUserId()));
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setRefreshToken(null);
        userRepository.save(user);
        resetToken.setUsed(true);
        passwordResetTokenRepository.save(resetToken);
        log.info("Password reset completed for userId={}", user.getId());
    }

    static String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    @Override
    public void verifyEmail(String token) {
        if (token == null || token.isBlank()) {
            throw new BadRequestException("Invalid or expired verification token");
        }
        if (emailVerificationTokenRepository == null) {
            throw new BadRequestException("Email verification is unavailable");
        }
        EmailVerificationToken verificationToken = emailVerificationTokenRepository
                .findByTokenHash(sha256Hex(token.trim()))
                .orElseThrow(() -> new BadRequestException("Invalid or expired verification token"));
        if (verificationToken.isUsed()
                || verificationToken.getExpiresAt() == null
                || verificationToken.getExpiresAt().isBefore(Instant.now())) {
            throw new BadRequestException("Invalid or expired verification token");
        }
        User user = userRepository.findById(verificationToken.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", verificationToken.getUserId()));
        user.setEmailVerified(true);
        userRepository.save(user);
        verificationToken.setUsed(true);
        emailVerificationTokenRepository.save(verificationToken);
        log.info("Email verified for userId={}", user.getId());
    }

    private UserResponse mapToUserResponse(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .email(user.getEmail())
                .phoneNumber(user.getPhoneNumber())
                .dateOfBirth(user.getDateOfBirth())
                .gender(user.getGender())
                .bloodGroup(user.getBloodGroup())
                .roles(user.getRoles())
                .profileImage(user.getProfileImage())
                .languagePreference(user.getLanguagePreference())
                .active(user.isActive())
                .emailVerified(user.isEmailVerified())
                .lastLogin(user.getLastLogin())
                .createdAt(user.getCreatedAt())
                .fullName(user.getFirstName() + " " + user.getLastName())
                .build();
    }
}
