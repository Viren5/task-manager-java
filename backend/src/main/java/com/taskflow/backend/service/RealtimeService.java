package com.taskflow.backend.service;

import com.taskflow.backend.dto.response.NotificationResponse;
import com.taskflow.backend.dto.response.TaskResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * Pushes real-time events to connected clients over STOMP/SockJS.
 * Mirrors the Node backend's socket.js emitToUser / emitToAll helpers.
 */
@Service
@RequiredArgsConstructor
public class RealtimeService {

    private final SimpMessagingTemplate messagingTemplate;

    /** Sends a private notification to one user (subscribed to /user/queue/notifications) */
    public void sendNotificationToUser(String userId, NotificationResponse notification) {
        messagingTemplate.convertAndSendToUser(userId, "/queue/notifications", notification);
    }

    /** Broadcasts a task lifecycle event to everyone (subscribed to /topic/tasks) */
    public void broadcastTaskEvent(String type, TaskResponse task) {
        messagingTemplate.convertAndSend("/topic/tasks", Map.of("type", type, "task", task));
    }

    /** Broadcasts a task deletion (only the id is available) */
    public void broadcastTaskDeleted(String taskId) {
        messagingTemplate.convertAndSend("/topic/tasks", Map.of("type", "deleted", "task", Map.of("_id", taskId)));
    }
}
