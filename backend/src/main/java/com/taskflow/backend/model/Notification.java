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
@Document(collection = "notifications")
public class Notification {

    @Id
    @JsonProperty("_id")
    private String id;

    @Field("recipient")
    private String recipientId;

    @Field("sender")
    private String senderId;

    private NotificationType type;

    private String message;

    @Field("task")
    private String taskId;

    @Builder.Default
    @com.fasterxml.jackson.annotation.JsonProperty("isRead")
    private boolean isRead = false;

    @CreatedDate
    private Instant createdAt;
}
