package com.taskflow.backend.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.taskflow.backend.model.User;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserSummary {
    @JsonProperty("_id")
    private String id;
    private String name;
    private String email;
    private String avatar;

    public static UserSummary from(User user) {
        if (user == null) return null;
        return UserSummary.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .avatar(user.getAvatar())
                .build();
    }
}
