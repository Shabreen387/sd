package com.swiftdispatch.tracking.dto;

public record TrackingSummary(String trackingNumber, String status, String currentLocation, int progress,
                              String estimatedDelivery, String lastUpdated) {
}
