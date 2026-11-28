package com.swiftdispatch.tracking.model;

import jakarta.persistence.*;

import java.time.Instant;

/** One checkpoint in a shipment's history (the timeline customers see). */
@Entity
@Table(name = "tracking_events", indexes = @Index(name = "idx_event_tn", columnList = "tracking_number"))
public class TrackingEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tracking_number", nullable = false, length = 32)
    private String trackingNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TrackingStatus status;

    private String location;
    private double latitude;
    private double longitude;

    @Column(length = 500)
    private String description;

    @Column(length = 50)
    private String actor;

    @Column(nullable = false)
    private Instant occurredAt;

    protected TrackingEvent() {
    }

    public TrackingEvent(String trackingNumber, TrackingStatus status, String location, double latitude,
                         double longitude, String description, String actor) {
        this.trackingNumber = trackingNumber;
        this.status = status;
        this.location = location;
        this.latitude = latitude;
        this.longitude = longitude;
        this.description = description;
        this.actor = actor;
        this.occurredAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getTrackingNumber() { return trackingNumber; }
    public TrackingStatus getStatus() { return status; }
    public String getLocation() { return location; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
    public String getDescription() { return description; }
    public String getActor() { return actor; }
    public Instant getOccurredAt() { return occurredAt; }
}
