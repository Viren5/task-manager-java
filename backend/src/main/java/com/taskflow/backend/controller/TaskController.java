package com.taskflow.backend.controller;

import com.taskflow.backend.dto.request.CommentRequest;
import com.taskflow.backend.dto.request.TaskRequest;
import com.taskflow.backend.dto.response.ApiResponse;
import com.taskflow.backend.dto.response.TaskResponse;
import com.taskflow.backend.security.SecurityUtils;
import com.taskflow.backend.service.TaskService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
public class TaskController {

    private final TaskService taskService;
    private final SecurityUtils securityUtils;

    @GetMapping
    public ApiResponse<List<TaskResponse>> getTasks(
            @RequestParam(required = false, defaultValue = "") String search,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String priority,
            @RequestParam(required = false) String assignedTo,
            @RequestParam(required = false) String createdBy,
            @RequestParam(required = false) String tag,
            @RequestParam(required = false, defaultValue = "createdAt") String sortBy,
            @RequestParam(required = false, defaultValue = "desc") String order,
            @RequestParam(required = false, defaultValue = "1") int page,
            @RequestParam(required = false, defaultValue = "10") int limit,
            @RequestParam(required = false) String dueBefore,
            @RequestParam(required = false) String dueAfter
    ) {
        return taskService.getTasks(securityUtils.getCurrentUser(), search, status, priority, assignedTo,
                createdBy, tag, sortBy, order, page, limit, dueBefore, dueAfter);
    }

    @GetMapping("/{id}")
    public ApiResponse<TaskResponse> getTask(@PathVariable String id) {
        return ApiResponse.ok(taskService.getTask(id));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<TaskResponse>> createTask(@Valid @RequestBody TaskRequest request) {
        TaskResponse response = taskService.createTask(securityUtils.getCurrentUser(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response));
    }

    @PutMapping("/{id}")
    public ApiResponse<TaskResponse> updateTask(@PathVariable String id, @RequestBody TaskRequest request) {
        TaskResponse response = taskService.updateTask(securityUtils.getCurrentUser(), id, request);
        return ApiResponse.ok(response);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Object> deleteTask(@PathVariable String id) {
        taskService.deleteTask(securityUtils.getCurrentUser(), id);
        return ApiResponse.message("Task deleted successfully");
    }

    @PostMapping("/{id}/comments")
    public ResponseEntity<ApiResponse<TaskResponse>> addComment(
            @PathVariable String id, @Valid @RequestBody CommentRequest request) {
        TaskResponse response = taskService.addComment(securityUtils.getCurrentUser(), id, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response));
    }
}
