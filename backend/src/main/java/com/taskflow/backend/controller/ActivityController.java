package com.taskflow.backend.controller;

import com.taskflow.backend.dto.response.ActivityLogResponse;
import com.taskflow.backend.dto.response.ApiResponse;
import com.taskflow.backend.security.SecurityUtils;
import com.taskflow.backend.service.ActivityLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/activity")
@RequiredArgsConstructor
public class ActivityController {

    private final ActivityLogService activityLogService;
    private final SecurityUtils securityUtils;

    @GetMapping
    public ApiResponse<List<ActivityLogResponse>> getActivityLogs(
            @RequestParam(required = false, defaultValue = "1") int page,
            @RequestParam(required = false, defaultValue = "20") int limit
    ) {
        return activityLogService.getLogs(securityUtils.getCurrentUser(), page, limit);
    }
}
