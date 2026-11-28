package com.swiftdispatch.notification.dto;

import jakarta.validation.constraints.NotBlank;

public record NotificationRequest(@NotBlank String recipient, String trackingNumber, @NotBlank String type,
                                  @NotBlank String title, @NotBlank String message, String receiverPhone) {
}
