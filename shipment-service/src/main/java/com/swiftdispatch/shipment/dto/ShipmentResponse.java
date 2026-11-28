package com.swiftdispatch.shipment.dto;

import com.swiftdispatch.shipment.model.Shipment;

import java.math.BigDecimal;
import java.time.Instant;

public record ShipmentResponse(
        String trackingNumber, String ownerUsername,
        String senderName, String senderPhone,
        String receiverName, String receiverPhone, String receiverAddress,
        String origin, String destination, double weightKg, String packageDescription,
        String serviceType, BigDecimal price, String bookingStatus, Instant createdAt,
        String liveStatus, String currentLocation, int progress, String estimatedDelivery) {

    public static ShipmentResponse from(Shipment s, TrackingSummary t) {
        TrackingSummary live = t != null ? t : TrackingSummary.unavailable(s.getTrackingNumber());
        return new ShipmentResponse(
                s.getTrackingNumber(), s.getOwnerUsername(),
                s.getSenderName(), s.getSenderPhone(),
                s.getReceiverName(), s.getReceiverPhone(), s.getReceiverAddress(),
                s.getOrigin(), s.getDestination(), s.getWeightKg(), s.getPackageDescription(),
                s.getServiceType().name(), s.getPrice(), s.getBookingStatus().name(), s.getCreatedAt(),
                live.status(), live.currentLocation(), live.progress(), live.estimatedDelivery());
    }
}
