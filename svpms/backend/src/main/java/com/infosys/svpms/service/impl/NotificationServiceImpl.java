package com.infosys.svpms.service.impl;

import com.infosys.svpms.entity.Notification;
import com.infosys.svpms.exception.ResourceNotFoundException;
import com.infosys.svpms.repository.NotificationRepository;
import com.infosys.svpms.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;

@Service @RequiredArgsConstructor @Slf4j
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository repo;

    @Async
    @Override
    public void send(Long recipientId, String recipientType, String title,
                     String message, Notification.NotificationType type,
                     Long refId, String refType) {
        try {
            repo.save(Notification.builder()
                .recipientId(recipientId).recipientType(recipientType)
                .title(title).message(message).type(type)
                .referenceId(refId).referenceType(refType)
                .build());
        } catch (Exception e) {
            log.error("Notification save failed: {}", e.getMessage());
        }
    }

    @Override
    public Page<Notification> getMyNotifications(Long recipientId, String recipientType, Pageable pageable) {
        return repo.findByRecipientIdAndRecipientTypeOrderByCreatedAtDesc(recipientId, recipientType, pageable);
    }

    @Override
    public long getUnreadCount(Long recipientId, String recipientType) {
        return repo.countByRecipientIdAndRecipientTypeAndIsReadFalse(recipientId, recipientType);
    }

    @Override
    @Transactional
    public void markRead(Long id, Long recipientId) {
        Notification n = repo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Notification", "id", id));
        if (!n.getRecipientId().equals(recipientId)) throw new ResourceNotFoundException("Notification", "id", id);
        n.setRead(true);
        n.setReadAt(LocalDateTime.now());
        repo.save(n);
    }

    @Override
    @Transactional
    public void markAllRead(Long recipientId, String recipientType) {
        repo.markAllAsRead(recipientId, recipientType);
    }
}
