package com.swiftdispatch.tracking.dto;

import jakarta.validation.constraints.NotBlank;

public record TrackingInitRequest(@NotBlank String trackingNumber, @NotBlank String ownerUsername,
                                  @NotBlank String origin, @NotBlank String destination,
                                  String serviceType, String receiverName, String receiverPhone) {
}
