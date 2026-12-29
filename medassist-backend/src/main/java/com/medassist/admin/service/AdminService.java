package com.medassist.admin.service;

import com.medassist.report.repository.MedicalReportRepository;
import com.medassist.user.dto.response.UserResponse;
import com.medassist.user.repository.UserRepository;
import com.medassist.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Application service encapsulating administrative user management and analytics queries.
 */
@Service
@RequiredArgsConstructor
public class AdminService {

    private final UserService userService;
    private final UserRepository userRepository;
    private final MedicalReportRepository reportRepository;

    public Page<UserResponse> getAllUsers(String keyword, Pageable pageable) {
        return userService.getAllUsers(keyword, pageable);
    }

    public void setUserStatus(String userId, boolean active) {
        userService.setUserActive(userId, active);
    }

    public void assignRole(String userId, String role) {
        userService.changeUserRole(userId, role);
    }

    public Map<String, Object> getAnalyticsOverview() {
        LocalDateTime last30Days = LocalDateTime.now().minusDays(30);
        return Map.of(
                "totalUsers", userRepository.count(),
                "activeUsers", userRepository.countByActive(true),
                "totalReports", reportRepository.count(),
                "reportsLast30Days", reportRepository.countByCreatedAtAfter(last30Days),
                "newUsersLast30Days", userRepository.countByCreatedAtAfter(last30Days)
        );
    }
}
