package com.offertrust.notification.service;

import com.offertrust.iam.domain.User;
import com.offertrust.notification.dto.NotificationResponse;
import com.offertrust.notification.enums.NotificationType;

import java.util.List;

public interface NotificationService {
    void send(User recipient, NotificationType type, String title, String message);
    List<NotificationResponse> getForUser(Long userId);
    long getUnreadCount(Long userId);
    NotificationResponse markAsRead(Long notificationId, Long userId);
}
