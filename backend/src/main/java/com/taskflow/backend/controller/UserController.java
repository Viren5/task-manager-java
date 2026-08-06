package com.taskflow.backend.controller;

import com.taskflow.backend.dto.request.UpdateProfileRequest;
import com.taskflow.backend.dto.request.UpdateUserRequest;
import com.taskflow.backend.dto.response.ApiResponse;
import com.taskflow.backend.dto.response.UserResponse;
import com.taskflow.backend.security.SecurityUtils;
import com.taskflow.backend.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final SecurityUtils securityUtils;

    @GetMapping
    public ApiResponse<List<UserResponse>> getUsers(
            @RequestParam(required = false, defaultValue = "") String search,
            @RequestParam(required = false) String role,
            @RequestParam(required = false, defaultValue = "1") int page,
            @RequestParam(required = false, defaultValue = "20") int limit
    ) {
        return userService.getUsers(search, role, page, limit);
    }

    @PutMapping("/profile")
    public ApiResponse<UserResponse> updateProfile(@RequestBody UpdateProfileRequest request) {
        UserResponse response = userService.updateProfile(securityUtils.getCurrentUser(), request);
        return ApiResponse.ok(response);
    }

    @GetMapping("/{id}")
    public ApiResponse<UserResponse> getUser(@PathVariable String id) {
        return ApiResponse.ok(userService.getUser(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<UserResponse> updateUser(@PathVariable String id, @RequestBody UpdateUserRequest request) {
        UserResponse response = userService.updateUser(securityUtils.getCurrentUser(), id, request);
        return ApiResponse.ok(response);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Object> deleteUser(@PathVariable String id) {
        userService.deleteUser(securityUtils.getCurrentUser(), id);
        return ApiResponse.message("User removed successfully");
    }
}
