package com.swiftdispatch.tracking.model;

import jakarta.persistence.*;

import java.time.Instant;

/** Live position and status of one shipment. */
@Entity
@Table(name = "tracking_records", indexes = @Index(name = "idx_tracking_status", columnList = "status, last_updated"))
public class TrackingRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String trackingNumber;

    @Column(nullable = false, length = 50)
    private String ownerUsername;

    @Column(nullable = false)
    private String origin;
    @Column(nullable = false)
    private String destination;
    private double originLat;
    private double originLng;
    private double destLat;
    private double destLng;
    private double distanceKm;

    private double currentLat;
    private double currentLng;
    private String currentLocation;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private TrackingStatus status;

    private int currentStep;
    private int totalSteps;

    @Column(length = 20)
    private String serviceType;
    private String receiverName;
    private String receiverPhone;

    private Instant estimatedDelivery;
    private Instant createdAt;
    @Column(name = "last_updated")
    private Instant lastUpdated;

    @Version
    private long version;

    protected TrackingRecord() {
    }

    public TrackingRecord(String trackingNumber, String ownerUsername, String origin, String destination,
                          double originLat, double originLng, double destLat, double destLng, double distanceKm,
                          int totalSteps, String serviceType, String receiverName, String receiverPhone,
                          Instant estimatedDelivery) {
        this.trackingNumber = trackingNumber;
        this.ownerUsername = ownerUsername;
        this.origin = origin;
        this.destination = destination;
        this.originLat = originLat;
        this.originLng = originLng;
        this.destLat = destLat;
        this.destLng = destLng;
        this.distanceKm = distanceKm;
        this.totalSteps = totalSteps;
        this.serviceType = serviceType;
        this.receiverName = receiverName;
        this.receiverPhone = receiverPhone;
        this.estimatedDelivery = estimatedDelivery;
        this.status = TrackingStatus.BOOKED;
        this.currentLat = originLat;
        this.currentLng = originLng;
        this.currentLocation = origin;
        this.createdAt = Instant.now();
        this.lastUpdated = this.createdAt;
    }

    public void moveTo(TrackingStatus status, int step, double lat, double lng, String location) {
        this.status = status;
        this.currentStep = step;
        this.currentLat = lat;
        this.currentLng = lng;
        this.currentLocation = location;
        this.lastUpdated = Instant.now();
    }

    public Long getId() { return id; }
    public String getTrackingNumber() { return trackingNumber; }
    public String getOwnerUsername() { return ownerUsername; }
    public String getOrigin() { return origin; }
    public String getDestination() { return destination; }
    public double getOriginLat() { return originLat; }
    public double getOriginLng() { return originLng; }
    public double getDestLat() { return destLat; }
    public double getDestLng() { return destLng; }
    public double getDistanceKm() { return distanceKm; }
    public double getCurrentLat() { return currentLat; }
    public double getCurrentLng() { return currentLng; }
    public String getCurrentLocation() { return currentLocation; }
    public TrackingStatus getStatus() { return status; }
    public int getCurrentStep() { return currentStep; }
    public int getTotalSteps() { return totalSteps; }
    public String getServiceType() { return serviceType; }
    public String getReceiverName() { return receiverName; }
    public String getReceiverPhone() { return receiverPhone; }
    public Instant getEstimatedDelivery() { return estimatedDelivery; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getLastUpdated() { return lastUpdated; }
}
