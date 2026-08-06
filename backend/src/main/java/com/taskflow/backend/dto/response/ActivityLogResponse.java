package com.taskflow.backend.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ActivityLogResponse {
    @JsonProperty("_id")
    private String id;
    private UserSummary user;
    private String action;
    private String entityType;
    private String entityId;
    private String details;
    private Instant createdAt;
}
