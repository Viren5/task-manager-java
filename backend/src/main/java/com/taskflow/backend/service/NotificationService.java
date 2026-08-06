package com.taskflow.backend.service;

import com.taskflow.backend.dto.response.ApiResponse;
import com.taskflow.backend.dto.response.NotificationResponse;
import com.taskflow.backend.dto.response.PaginationMeta;
import com.taskflow.backend.dto.response.UserSummary;
import com.taskflow.backend.exception.ResourceNotFoundException;
import com.taskflow.backend.model.Notification;
import com.taskflow.backend.model.NotificationType;
import com.taskflow.backend.model.Task;
import com.taskflow.backend.model.User;
import com.taskflow.backend.repository.NotificationRepository;
import com.taskflow.backend.repository.TaskRepository;
import com.taskflow.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final TaskRepository taskRepository;
    private final MongoTemplate mongoTemplate;
    private final RealtimeService realtimeService;

    /** Creates a notification and pushes it live to the recipient. Mirrors Node's createNotification helper. */
    public void createNotification(String recipientId, String senderId, NotificationType type, String message, String taskId) {
        if (recipientId == null || recipientId.equals(senderId)) return;

        Notification notification = Notification.builder()
                .recipientId(recipientId)
                .senderId(senderId)
                .type(type)
                .message(message)
                .taskId(taskId)
                .build();

        notification = notificationRepository.save(notification);

        User sender = senderId != null ? userRepository.findById(senderId).orElse(null) : null;
        Task task = taskId != null ? taskRepository.findById(taskId).orElse(null) : null;

        NotificationResponse response = toResponse(notification, sender, task);
        realtimeService.sendNotificationToUser(recipientId, response);
    }

    public ApiResponse<List<NotificationResponse>> getNotifications(User currentUser, int page, int limit, Boolean unreadOnly) {
        PageRequest pageRequest = PageRequest.of(Math.max(page - 1, 0), limit);

        Page<Notification> result = (unreadOnly != null && unreadOnly)
                ? notificationRepository.findByRecipientIdAndIsReadOrderByCreatedAtDesc(currentUser.getId(), false, pageRequest)
                : notificationRepository.findByRecipientIdOrderByCreatedAtDesc(currentUser.getId(), pageRequest);

        long unreadCount = notificationRepository.countByRecipientIdAndIsRead(currentUser.getId(), false);

        Map<String, User> usersById = userRepository
                .findAllById(result.getContent().stream()
                        .map(Notification::getSenderId)
                        .filter(java.util.Objects::nonNull)
                        .distinct()
                        .toList())
                .stream().collect(Collectors.toMap(User::getId, u -> u));

        Map<String, Task> tasksById = taskRepository
                .findAllById(result.getContent().stream()
                        .map(Notification::getTaskId)
                        .filter(java.util.Objects::nonNull)
                        .distinct()
                        .toList())
                .stream().collect(Collectors.toMap(Task::getId, t -> t));

        List<NotificationResponse> notifications = result.getContent().stream()
                .map(n -> toResponse(n, usersById.get(n.getSenderId()), tasksById.get(n.getTaskId())))
                .toList();

        PaginationMeta pagination = PaginationMeta.builder()
                .total(result.getTotalElements())
                .page(page)
                .pages(Math.max(result.getTotalPages(), 1))
                .limit(limit)
                .build();

        return ApiResponse.<List<NotificationResponse>>builder()
                .success(true)
                .data(notifications)
                .unreadCount(unreadCount)
                .pagination(pagination)
                .build();
    }

    public NotificationResponse markAsRead(User currentUser, String id) {
        Notification notification = notificationRepository.findById(id)
                .filter(n -> n.getRecipientId().equals(currentUser.getId()))
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));

        notification.setRead(true);
        notification = notificationRepository.save(notification);

        User sender = notification.getSenderId() != null
                ? userRepository.findById(notification.getSenderId()).orElse(null) : null;
        Task task = notification.getTaskId() != null
                ? taskRepository.findById(notification.getTaskId()).orElse(null) : null;

        return toResponse(notification, sender, task);
    }

    public void markAllAsRead(User currentUser) {
        Query query = Query.query(
                Criteria.where("recipientId").is(currentUser.getId()).and("isRead").is(false));
        Update update = Update.update("isRead", true);
        mongoTemplate.updateMulti(query, update, Notification.class);
    }

    public void deleteNotification(User currentUser, String id) {
        Notification notification = notificationRepository.findById(id)
                .filter(n -> n.getRecipientId().equals(currentUser.getId()))
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        notificationRepository.delete(notification);
    }

    private NotificationResponse toResponse(Notification n, User sender, Task task) {
        return NotificationResponse.builder()
                .id(n.getId())
                .sender(UserSummary.from(sender))
                .type(n.getType())
                .message(n.getMessage())
                .task(task != null
                        ? NotificationResponse.TaskRef.builder().id(task.getId()).title(task.getTitle()).build()
                        : null)
                .isRead(n.isRead())
                .createdAt(n.getCreatedAt())
                .build();
    }
}
