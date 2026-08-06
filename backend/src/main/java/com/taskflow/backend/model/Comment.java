package com.taskflow.backend.model;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Comment {

    @Id
    @JsonProperty("_id")
    @Builder.Default
    private String id = java.util.UUID.randomUUID().toString();

    @Field("user")
    private String userId;

    private String text;

    @Builder.Default
    private Instant createdAt = Instant.now();
}
