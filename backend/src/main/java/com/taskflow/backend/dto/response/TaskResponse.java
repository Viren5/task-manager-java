package com.taskflow.backend.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.taskflow.backend.model.TaskPriority;
import com.taskflow.backend.model.TaskStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaskResponse {
    @JsonProperty("_id")
    private String id;
    private String title;
    private String description;
    private TaskStatus status;
    private TaskPriority priority;
    private Instant dueDate;
    private List<String> tags;
    private UserSummary assignedTo;
    private UserSummary createdBy;
    private List<CommentResponse> comments;
    private List<String> attachments;
    private Instant completedAt;
    private Instant createdAt;
    private Instant updatedAt;
}
