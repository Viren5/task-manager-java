package com.taskflow.backend.dto.request;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateProfileRequest {
    private String name;

    @Size(max = 300)
    private String bio;

    private String avatar;

    @Size(min = 6, message = "Password must be at least 6 characters")
    private String password;
}
