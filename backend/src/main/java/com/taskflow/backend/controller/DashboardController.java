package com.taskflow.backend.controller;

import com.taskflow.backend.dto.response.ApiResponse;
import com.taskflow.backend.dto.response.DashboardStatsResponse;
import com.taskflow.backend.security.SecurityUtils;
import com.taskflow.backend.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;
    private final SecurityUtils securityUtils;

    @GetMapping("/stats")
    public ApiResponse<DashboardStatsResponse> getStats() {
        DashboardStatsResponse response = dashboardService.getStats(securityUtils.getCurrentUser());
        return ApiResponse.ok(response);
    }
}
