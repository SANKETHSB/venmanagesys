package com.infosys.svpms.service;

import com.infosys.svpms.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface NotificationService {
    void send(Long recipientId, String recipientType, String title,
              String message, Notification.NotificationType type,
              Long refId, String refType);
    Page<Notification> getMyNotifications(Long recipientId, String recipientType, Pageable pageable);
    long getUnreadCount(Long recipientId, String recipientType);
    void markRead(Long notificationId, Long recipientId);
    void markAllRead(Long recipientId, String recipientType);
}
