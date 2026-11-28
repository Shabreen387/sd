package com.swiftdispatch.shipment.dto;

public record TrackingInitRequest(String trackingNumber, String ownerUsername, String origin, String destination,
                                  String serviceType, String receiverName, String receiverPhone) {
}
