package com.medassist.health.controller;

import com.medassist.health.dto.response.HealthTwinResponse;
import com.medassist.health.service.HealthService;
import com.medassist.user.dto.response.UserResponse;
import com.medassist.user.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.userdetails.UserDetails;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class HealthControllerTest {

    @Test
    void getHealthTwinReturnsServiceResponseForAuthenticatedUser() {
        HealthService healthService = mock(HealthService.class);
        UserService userService = mock(UserService.class);
        UserDetails userDetails = mock(UserDetails.class);
        when(userDetails.getUsername()).thenReturn("user-1@example.com");
        when(userService.getCurrentUser("user-1@example.com"))
                .thenReturn(UserResponse.builder().id("user-1").build());
        when(healthService.getHealthTwin("user-1"))
                .thenReturn(HealthTwinResponse.builder().healthScore(82).build());

        HealthController controller = new HealthController(healthService, userService);
        ResponseEntity<?> response = controller.getHealthTwin(userDetails);

        assertEquals(200, response.getStatusCode().value());
        assertNotNull(response.getBody());
        verify(healthService).getHealthTwin("user-1");
    }

    @Test
    void recalculateInvokesServiceForAuthenticatedUser() {
        HealthService healthService = mock(HealthService.class);
        UserService userService = mock(UserService.class);
        UserDetails userDetails = mock(UserDetails.class);
        when(userDetails.getUsername()).thenReturn("user-1@example.com");
        when(userService.getCurrentUser("user-1@example.com"))
                .thenReturn(UserResponse.builder().id("user-1").build());

        HealthController controller = new HealthController(healthService, userService);
        ResponseEntity<?> response = controller.recalculate(userDetails);

        assertEquals(200, response.getStatusCode().value());
        verify(healthService).recalculateHealthScore("user-1");
    }
}
