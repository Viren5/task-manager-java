package com.taskflow.backend.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.taskflow.backend.model.NotificationType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationResponse {
    @JsonProperty("_id")
    private String id;
    private UserSummary sender;
    private NotificationType type;
    private String message;
    private TaskRef task;
    @JsonProperty("isRead")
    private boolean isRead;
    private Instant createdAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TaskRef {
        @JsonProperty("_id")
        private String id;
        private String title;
    }
}
