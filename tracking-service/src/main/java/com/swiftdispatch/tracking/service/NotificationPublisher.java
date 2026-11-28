package com.swiftdispatch.tracking.service;

import com.swiftdispatch.tracking.client.NotificationClient;
import com.swiftdispatch.tracking.dto.NotificationRequest;
import com.swiftdispatch.tracking.model.TrackingRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Turns tracking milestones into customer alerts. Notification delivery is best-effort:
 * a notification outage never blocks a location update.
 */
@Component
public class NotificationPublisher {

    private static final Logger log = LoggerFactory.getLogger(NotificationPublisher.class);
    private static final DateTimeFormatter ETA = DateTimeFormatter.ofPattern("EEE d MMM, h:mm a")
            .withZone(ZoneId.of("Asia/Kolkata"));

    private final NotificationClient client;

    public NotificationPublisher(NotificationClient client) {
        this.client = client;
    }

    public void publish(TrackingRecord r, String note) {
        String tn = r.getTrackingNumber();
        String title;
        String message;
        switch (r.getStatus()) {
            case BOOKED -> {
                title = "Shipment booked";
                message = "Your shipment " + tn + " from " + r.getOrigin() + " to " + r.getDestination()
                        + " is booked. Estimated delivery: " + ETA.format(r.getEstimatedDelivery()) + ".";
            }
            case PICKED_UP -> {
                title = "Picked up";
                message = "Our courier has picked up " + tn + " in " + r.getOrigin() + ".";
            }
            case IN_TRANSIT -> {
                boolean firstLeg = r.getCurrentStep() <= 1;
                title = firstLeg ? "In transit" : "Halfway there";
                message = firstLeg
                        ? tn + " has left the " + r.getOrigin() + " hub and is on its way to " + r.getDestination() + "."
                        : tn + " is now " + r.getCurrentLocation() + ", about halfway to " + r.getDestination() + ".";
            }
            case OUT_FOR_DELIVERY -> {
                title = "Out for delivery";
                message = tn + " is out for delivery in " + r.getDestination() + " and will reach "
                        + nullSafe(r.getReceiverName(), "the receiver") + " today.";
            }
            case DELIVERED -> {
                title = "Delivered";
                message = tn + " was delivered to " + nullSafe(r.getReceiverName(), "the receiver")
                        + " in " + r.getDestination() + ".";
            }
            case CANCELLED -> {
                title = "Shipment cancelled";
                message = "Shipment " + tn + " has been cancelled.";
            }
            default -> throw new IllegalStateException("Unexpected status " + r.getStatus());
        }
        if (note != null && !note.isBlank()) {
            message = message + " Note: " + note.trim();
        }
        send(new NotificationRequest(r.getOwnerUsername(), tn, r.getStatus().name(), title, message,
                r.getReceiverPhone()));
    }

    private void send(NotificationRequest request) {
        try {
            client.send(request);
        } catch (RuntimeException e) {
            log.warn("Notification for {} ({}) not delivered: {}", request.trackingNumber(), request.type(),
                    e.getMessage());
        }
    }

    private static String nullSafe(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
