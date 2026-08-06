package com.taskflow.backend.service;

import com.taskflow.backend.dto.response.CommentResponse;
import com.taskflow.backend.dto.response.TaskResponse;
import com.taskflow.backend.dto.response.UserSummary;
import com.taskflow.backend.model.Comment;
import com.taskflow.backend.model.Task;
import com.taskflow.backend.model.User;
import com.taskflow.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class TaskConverter {

    private final UserRepository userRepository;

    /** Batch-loads referenced users so populating a page of tasks costs one query, not N. */
    public List<TaskResponse> toResponses(List<Task> tasks) {
        Set<String> userIds = new HashSet<>();
        for (Task t : tasks) {
            if (t.getAssignedToId() != null) userIds.add(t.getAssignedToId());
            if (t.getCreatedById() != null) userIds.add(t.getCreatedById());
            for (Comment c : t.getComments()) {
                if (c.getUserId() != null) userIds.add(c.getUserId());
            }
        }

        Map<String, User> usersById = userIds.isEmpty()
                ? Map.of()
                : userRepository.findAllById(userIds).stream().collect(Collectors.toMap(User::getId, u -> u));

        return tasks.stream().map(t -> TaskResponse.builder()
                .id(t.getId())
                .title(t.getTitle())
                .description(t.getDescription())
                .status(t.getStatus())
                .priority(t.getPriority())
                .dueDate(t.getDueDate())
                .tags(t.getTags())
                .assignedTo(t.getAssignedToId() != null ? UserSummary.from(usersById.get(t.getAssignedToId())) : null)
                .createdBy(UserSummary.from(usersById.get(t.getCreatedById())))
                .comments(t.getComments().stream().map(c -> CommentResponse.builder()
                        .id(c.getId())
                        .user(UserSummary.from(usersById.get(c.getUserId())))
                        .text(c.getText())
                        .createdAt(c.getCreatedAt())
                        .build()).toList())
                .attachments(t.getAttachments())
                .completedAt(t.getCompletedAt())
                .createdAt(t.getCreatedAt())
                .updatedAt(t.getUpdatedAt())
                .build()
        ).toList();
    }
}
