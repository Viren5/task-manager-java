package com.taskflow.backend.dto.request;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class TaskRequest {

    @Size(max = 150, message = "Title must be under 150 characters")
    private String title;

    @Size(max = 2000)
    private String description;

    private String status;   // "todo" | "in-progress" | "review" | "done"
    private String priority; // "low" | "medium" | "high" | "urgent"
    private String dueDate;  // accepts "YYYY-MM-DD" or full ISO-8601 instant
    private List<String> tags;
    private String assignedTo; // user id, or null/blank for unassigned
}
