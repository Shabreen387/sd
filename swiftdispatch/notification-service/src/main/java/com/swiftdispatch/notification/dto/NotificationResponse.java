package com.swiftdispatch.notification.dto;

import com.swiftdispatch.notification.model.Notification;

import java.time.Instant;

public record NotificationResponse(Long id, String trackingNumber, String type, String title, String message,
                                   String channels, boolean read, Instant createdAt) {

    public static NotificationResponse from(Notification n) {
        return new NotificationResponse(n.getId(), n.getTrackingNumber(), n.getType(), n.getTitle(),
                n.getMessage(), n.getChannels(), n.isRead(), n.getCreatedAt());
    }
}
