package com.swiftdispatch.tracking.dto;

import java.util.List;

public record TrackingDetails(
        String trackingNumber, String ownerUsername, String origin, String destination, String serviceType,
        String status, int progress, String currentLocation,
        Point current, Point originPoint, Point destinationPoint,
        double distanceKm, int currentStep, int totalSteps,
        String estimatedDelivery, String lastUpdated, String receiverName,
        List<Event> events) {

    public record Point(double lat, double lng) {
    }

    public record Event(String status, String location, double lat, double lng,
                        String description, String actor, String timestamp) {
    }
}
