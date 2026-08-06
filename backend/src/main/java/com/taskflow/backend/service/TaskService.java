package com.taskflow.backend.service;

import com.taskflow.backend.dto.request.CommentRequest;
import com.taskflow.backend.dto.request.TaskRequest;
import com.taskflow.backend.dto.response.ApiResponse;
import com.taskflow.backend.dto.response.CommentResponse;
import com.taskflow.backend.dto.response.PaginationMeta;
import com.taskflow.backend.dto.response.TaskResponse;
import com.taskflow.backend.dto.response.UserSummary;
import com.taskflow.backend.exception.ForbiddenException;
import com.taskflow.backend.exception.ResourceNotFoundException;
import com.taskflow.backend.model.Comment;
import com.taskflow.backend.model.NotificationType;
import com.taskflow.backend.model.Role;
import com.taskflow.backend.model.Task;
import com.taskflow.backend.model.TaskPriority;
import com.taskflow.backend.model.TaskStatus;
import com.taskflow.backend.model.User;
import com.taskflow.backend.repository.TaskRepository;
import com.taskflow.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TaskService {

    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final MongoTemplate mongoTemplate;
    private final ActivityLogService activityLogService;
    private final NotificationService notificationService;
    private final RealtimeService realtimeService;
    private final TaskConverter taskConverter;

    public ApiResponse<List<TaskResponse>> getTasks(User currentUser, String search, String status, String priority,
                                                      String assignedTo, String createdBy, String tag,
                                                      String sortBy, String order, int page, int limit,
                                                      String dueBefore, String dueAfter) {

        Query query = new Query();
        List<Criteria> andCriteria = new java.util.ArrayList<>();

        if (search != null && !search.isBlank()) {
            Pattern pattern = Pattern.compile(Pattern.quote(search), Pattern.CASE_INSENSITIVE);
            andCriteria.add(new Criteria().orOperator(
                    Criteria.where("title").regex(pattern),
                    Criteria.where("description").regex(pattern)
            ));
        }
        if (status != null && !status.isBlank()) {
            andCriteria.add(Criteria.where("status").is(TaskStatus.fromValue(status)));
        }
        if (priority != null && !priority.isBlank()) {
            andCriteria.add(Criteria.where("priority").is(TaskPriority.fromValue(priority)));
        }
        if (assignedTo != null && !assignedTo.isBlank()) {
            andCriteria.add("unassigned".equals(assignedTo)
                    ? Criteria.where("assignedToId").isNull()
                    : Criteria.where("assignedToId").is(assignedTo));
        }
        if (createdBy != null && !createdBy.isBlank()) {
            andCriteria.add(Criteria.where("createdById").is(createdBy));
        }
        if (tag != null && !tag.isBlank()) {
            andCriteria.add(Criteria.where("tags").is(tag));
        }
        if ((dueBefore != null && !dueBefore.isBlank()) || (dueAfter != null && !dueAfter.isBlank())) {
            Criteria dueCriteria = Criteria.where("dueDate");
            if (dueBefore != null && !dueBefore.isBlank()) dueCriteria = dueCriteria.lte(parseFlexibleInstant(dueBefore));
            if (dueAfter != null && !dueAfter.isBlank()) dueCriteria = dueCriteria.gte(parseFlexibleInstant(dueAfter));
            andCriteria.add(dueCriteria);
        }

        // Members only see tasks they created or are assigned to; admins see everything
        if (currentUser.getRole() != Role.ADMIN) {
            andCriteria.add(new Criteria().orOperator(
                    Criteria.where("createdById").is(currentUser.getId()),
                    Criteria.where("assignedToId").is(currentUser.getId())
            ));
        }

        if (!andCriteria.isEmpty()) {
            query.addCriteria(new Criteria().andOperator(andCriteria.toArray(new Criteria[0])));
        }

        long total = mongoTemplate.count(query, Task.class);

        String sortField = mapSortField(sortBy);
        Sort.Direction direction = "asc".equalsIgnoreCase(order) ? Sort.Direction.ASC : Sort.Direction.DESC;
        query.with(Sort.by(direction, sortField));
        query.with(PageRequest.of(Math.max(page - 1, 0), limit));

        List<Task> tasks = mongoTemplate.find(query, Task.class);
        List<TaskResponse> responses = taskConverter.toResponses(tasks);

        PaginationMeta pagination = PaginationMeta.builder()
                .total(total)
                .page(page)
                .pages((int) Math.max(Math.ceil((double) total / limit), 1))
                .limit(limit)
                .build();

        return ApiResponse.ok(responses, pagination);
    }

    public TaskResponse getTask(String id) {
        Task task = taskRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found"));
        return taskConverter.toResponses(List.of(task)).get(0);
    }

    public TaskResponse createTask(User currentUser, TaskRequest request) {
        if (request.getTitle() == null || request.getTitle().isBlank()) {
            throw new com.taskflow.backend.exception.BadRequestException("Task title is required");
        }

        Task task = Task.builder()
                .title(request.getTitle())
                .description(request.getDescription() != null ? request.getDescription() : "")
                .status(request.getStatus() != null ? TaskStatus.fromValue(request.getStatus()) : TaskStatus.TODO)
                .priority(request.getPriority() != null ? TaskPriority.fromValue(request.getPriority()) : TaskPriority.MEDIUM)
                .dueDate(parseFlexibleInstant(request.getDueDate()))
                .tags(request.getTags() != null ? request.getTags() : List.of())
                .assignedToId(blankToNull(request.getAssignedTo()))
                .createdById(currentUser.getId())
                .build();

        task = taskRepository.save(task);

        activityLogService.log(currentUser.getId(), "Created task", "task", task.getId(),
                currentUser.getName() + " created task \"" + task.getTitle() + "\"");

        if (task.getAssignedToId() != null) {
            notificationService.createNotification(
                    task.getAssignedToId(), currentUser.getId(), NotificationType.TASK_ASSIGNED,
                    currentUser.getName() + " assigned you a new task: \"" + task.getTitle() + "\"",
                    task.getId());
        }

        TaskResponse response = taskConverter.toResponses(List.of(task)).get(0);
        realtimeService.broadcastTaskEvent("created", response);
        return response;
    }

    public TaskResponse updateTask(User currentUser, String id, TaskRequest request) {
        Task task = taskRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found"));

        boolean isOwnerOrAssignee = task.getCreatedById().equals(currentUser.getId())
                || (task.getAssignedToId() != null && task.getAssignedToId().equals(currentUser.getId()));

        if (currentUser.getRole() != Role.ADMIN && !isOwnerOrAssignee) {
            throw new ForbiddenException("Not authorized to update this task");
        }

        String previousAssignee = task.getAssignedToId();

        if (request.getTitle() != null) task.setTitle(request.getTitle());
        if (request.getDescription() != null) task.setDescription(request.getDescription());
        if (request.getPriority() != null) task.setPriority(TaskPriority.fromValue(request.getPriority()));
        if (request.getDueDate() != null) task.setDueDate(parseFlexibleInstant(request.getDueDate()));
        if (request.getTags() != null) task.setTags(request.getTags());
        if (request.getAssignedTo() != null) task.setAssignedToId(blankToNull(request.getAssignedTo()));

        String newStatus = request.getStatus();
        if (newStatus != null) {
            TaskStatus status = TaskStatus.fromValue(newStatus);
            task.setStatus(status);
            task.setCompletedAt(status == TaskStatus.DONE ? Instant.now() : null);
        }

        task = taskRepository.save(task);

        activityLogService.log(currentUser.getId(), "Updated task", "task", task.getId(),
                currentUser.getName() + " updated task \"" + task.getTitle() + "\"");

        String assignedTo = task.getAssignedToId();
        if (assignedTo != null && !assignedTo.equals(previousAssignee)) {
            notificationService.createNotification(
                    assignedTo, currentUser.getId(), NotificationType.TASK_ASSIGNED,
                    currentUser.getName() + " assigned you a task: \"" + task.getTitle() + "\"",
                    task.getId());
        } else if (task.getAssignedToId() != null) {
            boolean isDone = task.getStatus() == TaskStatus.DONE;
            notificationService.createNotification(
                    task.getAssignedToId(), currentUser.getId(),
                    isDone ? NotificationType.TASK_COMPLETED : NotificationType.TASK_UPDATED,
                    isDone
                            ? currentUser.getName() + " marked \"" + task.getTitle() + "\" as done"
                            : currentUser.getName() + " updated task \"" + task.getTitle() + "\"",
                    task.getId());
        }

        TaskResponse response = taskConverter.toResponses(List.of(task)).get(0);
        realtimeService.broadcastTaskEvent("updated", response);
        return response;
    }

    public void deleteTask(User currentUser, String id) {
        Task task = taskRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found"));

        boolean isOwner = task.getCreatedById().equals(currentUser.getId());
        if (currentUser.getRole() != Role.ADMIN && !isOwner) {
            throw new ForbiddenException("Not authorized to delete this task");
        }

        taskRepository.deleteById(id);

        activityLogService.log(currentUser.getId(), "Deleted task", "task", id,
                currentUser.getName() + " deleted task \"" + task.getTitle() + "\"");

        if (task.getAssignedToId() != null) {
            notificationService.createNotification(
                    task.getAssignedToId(), currentUser.getId(), NotificationType.TASK_DELETED,
                    currentUser.getName() + " deleted task \"" + task.getTitle() + "\"",
                    task.getId());
        }

        realtimeService.broadcastTaskDeleted(id);
    }

    public TaskResponse addComment(User currentUser, String id, CommentRequest request) {
        Task task = taskRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Task not found"));

        Comment comment = Comment.builder()
                .userId(currentUser.getId())
                .text(request.getText())
                .build();

        task.getComments().add(comment);
        task = taskRepository.save(task);

        String recipient = !task.getCreatedById().equals(currentUser.getId())
                ? task.getCreatedById()
                : task.getAssignedToId();

        if (recipient != null) {
            notificationService.createNotification(
                    recipient, currentUser.getId(), NotificationType.TASK_COMMENT,
                    currentUser.getName() + " commented on \"" + task.getTitle() + "\"",
                    task.getId());
        }

        TaskResponse response = taskConverter.toResponses(List.of(task)).get(0);
        realtimeService.broadcastTaskEvent("updated", response);
        return response;
    }

    // ---------- helpers ----------

    private String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value;
    }

    private Instant parseFlexibleInstant(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return Instant.parse(value);
        } catch (java.time.format.DateTimeParseException e) {
            // Fall back to a plain "YYYY-MM-DD" date, interpreted as UTC midnight
            return java.time.LocalDate.parse(value).atStartOfDay(java.time.ZoneOffset.UTC).toInstant();
        }
    }

    private String mapSortField(String sortBy) {
        if (sortBy == null) return "createdAt";
        return switch (sortBy) {
            case "dueDate" -> "dueDate";
            case "priority" -> "priority";
            case "title" -> "title";
            default -> "createdAt";
        };
    }
}
