package com.taskflow.backend.service;

import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Service;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.security.Principal;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks which users currently have an open WebSocket session and broadcasts
 * the online user id list to /topic/presence, mirroring the Node backend's
 * Socket.IO presence:update event.
 */
@Service
@RequiredArgsConstructor
public class PresenceService {

    private final SimpMessagingTemplate messagingTemplate;

    // userId -> set of active session ids (a user can have multiple tabs/devices)
    private final Map<String, Set<String>> onlineUsers = new ConcurrentHashMap<>();

    @EventListener
    public void handleConnect(SessionConnectedEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        Principal user = accessor.getUser();
        if (user == null) return;

        onlineUsers.computeIfAbsent(user.getName(), k -> ConcurrentHashMap.newKeySet())
                .add(accessor.getSessionId());

        broadcastPresence();
    }

    @EventListener
    public void handleDisconnect(SessionDisconnectEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        Principal user = accessor.getUser();
        if (user == null) return;

        Set<String> sessions = onlineUsers.get(user.getName());
        if (sessions != null) {
            sessions.remove(accessor.getSessionId());
            if (sessions.isEmpty()) onlineUsers.remove(user.getName());
        }

        broadcastPresence();
    }

    private void broadcastPresence() {
        messagingTemplate.convertAndSend("/topic/presence", Map.of("onlineUserIds", onlineUsers.keySet()));
    }
}
