package com.taskflow.backend.controller;

import com.taskflow.backend.dto.response.ApiResponse;
import com.taskflow.backend.dto.response.NotificationResponse;
import com.taskflow.backend.security.SecurityUtils;
import com.taskflow.backend.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;
    private final SecurityUtils securityUtils;

    @GetMapping
    public ApiResponse<List<NotificationResponse>> getNotifications(
            @RequestParam(required = false, defaultValue = "1") int page,
            @RequestParam(required = false, defaultValue = "15") int limit,
            @RequestParam(required = false, name = "unreadOnly") Boolean unreadOnly
    ) {
        return notificationService.getNotifications(securityUtils.getCurrentUser(), page, limit, unreadOnly);
    }

    @PutMapping("/{id}/read")
    public ApiResponse<NotificationResponse> markAsRead(@PathVariable String id) {
        NotificationResponse response = notificationService.markAsRead(securityUtils.getCurrentUser(), id);
        return ApiResponse.ok(response);
    }

    @PutMapping("/read-all")
    public ApiResponse<Object> markAllAsRead() {
        notificationService.markAllAsRead(securityUtils.getCurrentUser());
        return ApiResponse.message("All notifications marked as read");
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Object> deleteNotification(@PathVariable String id) {
        notificationService.deleteNotification(securityUtils.getCurrentUser(), id);
        return ApiResponse.message("Notification deleted");
    }
}
