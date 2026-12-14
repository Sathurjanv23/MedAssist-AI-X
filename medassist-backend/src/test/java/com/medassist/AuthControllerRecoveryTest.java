package com.medassist;

import com.medassist.auth.controller.AuthController;
import com.medassist.auth.dto.request.ForgotPasswordRequest;
import com.medassist.auth.service.AuthService;
import com.medassist.common.response.ApiResponse;
import com.medassist.user.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;

class AuthControllerRecoveryTest {

    @Test
    void forgotPassword_returnsIdenticalGenericResponseForAnyEmail() {
        AuthController controller = new AuthController(mock(AuthService.class), mock(UserService.class));

        ResponseEntity<ApiResponse<Void>> existingResp = controller.forgotPassword(
                ForgotPasswordRequest.builder().email("existing@example.com").build());
        ResponseEntity<ApiResponse<Void>> missingResp = controller.forgotPassword(
                ForgotPasswordRequest.builder().email("missing@example.com").build());

        assertEquals(HttpStatus.OK, existingResp.getStatusCode());
        assertEquals(HttpStatus.OK, missingResp.getStatusCode());
        assertNotNull(existingResp.getBody());
        assertNotNull(missingResp.getBody());
        assertEquals(existingResp.getBody().getMessage(), missingResp.getBody().getMessage());
    }
}
