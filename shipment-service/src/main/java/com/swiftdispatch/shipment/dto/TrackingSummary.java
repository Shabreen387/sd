package com.swiftdispatch.shipment.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TrackingSummary(String trackingNumber, String status, String currentLocation, int progress,
                              String estimatedDelivery, String lastUpdated) {

    public static TrackingSummary unavailable(String trackingNumber) {
        return new TrackingSummary(trackingNumber, "UNKNOWN", null, 0, null, null);
    }
}
