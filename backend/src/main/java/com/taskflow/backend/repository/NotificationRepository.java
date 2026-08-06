package com.taskflow.backend.repository;

import com.taskflow.backend.model.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface NotificationRepository extends MongoRepository<Notification, String> {

    Page<Notification> findByRecipientIdOrderByCreatedAtDesc(String recipientId, Pageable pageable);

    Page<Notification> findByRecipientIdAndIsReadOrderByCreatedAtDesc(
            String recipientId, boolean isRead, Pageable pageable);

    long countByRecipientIdAndIsRead(String recipientId, boolean isRead);
}
