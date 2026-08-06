package com.taskflow.backend.service;

import com.taskflow.backend.dto.response.ActivityLogResponse;
import com.taskflow.backend.dto.response.ApiResponse;
import com.taskflow.backend.dto.response.PaginationMeta;
import com.taskflow.backend.dto.response.UserSummary;
import com.taskflow.backend.model.ActivityLog;
import com.taskflow.backend.model.Role;
import com.taskflow.backend.model.User;
import com.taskflow.backend.repository.ActivityLogRepository;
import com.taskflow.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ActivityLogService {

    private final ActivityLogRepository activityLogRepository;
    private final UserRepository userRepository;

    public void log(String userId, String action, String entityType, String entityId, String details) {
        try {
            ActivityLog log = ActivityLog.builder()
                    .userId(userId)
                    .action(action)
                    .entityType(entityType)
                    .entityId(entityId)
                    .details(details)
                    .build();
            activityLogRepository.save(log);
        } catch (Exception e) {
            // Never let audit logging break the primary request flow
            System.err.println("Failed to log activity: " + e.getMessage());
        }
    }

    public ApiResponse<List<ActivityLogResponse>> getLogs(User currentUser, int page, int limit) {
        PageRequest pageRequest = PageRequest.of(Math.max(page - 1, 0), limit);

        Page<ActivityLog> result = currentUser.getRole() == Role.ADMIN
                ? activityLogRepository.findAllByOrderByCreatedAtDesc(pageRequest)
                : activityLogRepository.findByUserIdOrderByCreatedAtDesc(currentUser.getId(), pageRequest);

        // Batch-load the users referenced in this page to avoid N+1 lookups
        Map<String, User> usersById = userRepository
                .findAllById(result.getContent().stream().map(ActivityLog::getUserId).distinct().toList())
                .stream()
                .collect(Collectors.toMap(User::getId, u -> u));

        List<ActivityLogResponse> logs = result.getContent().stream()
                .map(log -> ActivityLogResponse.builder()
                        .id(log.getId())
                        .user(UserSummary.from(usersById.get(log.getUserId())))
                        .action(log.getAction())
                        .entityType(log.getEntityType())
                        .entityId(log.getEntityId())
                        .details(log.getDetails())
                        .createdAt(log.getCreatedAt())
                        .build())
                .toList();

        PaginationMeta pagination = PaginationMeta.builder()
                .total(result.getTotalElements())
                .page(page)
                .pages(Math.max(result.getTotalPages(), 1))
                .limit(limit)
                .build();

        return ApiResponse.ok(logs, pagination);
    }
}
