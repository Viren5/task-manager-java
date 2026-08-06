package com.taskflow.backend.dto.request;

import lombok.Data;

@Data
public class UpdateUserRequest {
    private String name;
    private String role;      // "admin" | "member"
    private Boolean isActive;
}
