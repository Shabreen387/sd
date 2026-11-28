package com.swiftdispatch.tracking.dto;

public record NotificationRequest(String recipient, String trackingNumber, String type, String title,
                                  String message, String receiverPhone) {
}
