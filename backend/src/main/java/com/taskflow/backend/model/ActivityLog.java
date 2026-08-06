package com.taskflow.backend.model;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "activitylogs")
public class ActivityLog {

    @Id
    @JsonProperty("_id")
    private String id;

    @Field("user")
    private String userId;

    private String action;

    private String entityType; // "task" | "user" | "auth"

    private String entityId;

    @Builder.Default
    private String details = "";

    @CreatedDate
    private Instant createdAt;
}
