package com.taskflow.backend.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.taskflow.backend.model.Role;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponse {
    @JsonProperty("_id")
    private String id;
    private String name;
    private String email;
    private Role role;
    private String avatar;
    private String token;
}
