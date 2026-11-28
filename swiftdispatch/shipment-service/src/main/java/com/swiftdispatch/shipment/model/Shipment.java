package com.swiftdispatch.shipment.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "shipments", indexes = @Index(name = "idx_shipment_owner", columnList = "owner_username"))
public class Shipment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String trackingNumber;

    @Column(name = "owner_username", nullable = false, length = 50)
    private String ownerUsername;

    @Column(nullable = false)
    private String senderName;
    @Column(nullable = false)
    private String senderPhone;
    @Column(nullable = false)
    private String receiverName;
    @Column(nullable = false)
    private String receiverPhone;
    private String receiverAddress;

    @Column(nullable = false)
    private String origin;
    @Column(nullable = false)
    private String destination;

    @Column(nullable = false)
    private double weightKg;
    private String packageDescription;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ServiceType serviceType;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BookingStatus bookingStatus = BookingStatus.CONFIRMED;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    protected Shipment() {
    }

    public Shipment(String trackingNumber, String ownerUsername, String senderName, String senderPhone,
                    String receiverName, String receiverPhone, String receiverAddress,
                    String origin, String destination, double weightKg, String packageDescription,
                    ServiceType serviceType, BigDecimal price) {
        this.trackingNumber = trackingNumber;
        this.ownerUsername = ownerUsername;
        this.senderName = senderName;
        this.senderPhone = senderPhone;
        this.receiverName = receiverName;
        this.receiverPhone = receiverPhone;
        this.receiverAddress = receiverAddress;
        this.origin = origin;
        this.destination = destination;
        this.weightKg = weightKg;
        this.packageDescription = packageDescription;
        this.serviceType = serviceType;
        this.price = price;
    }

    public void cancel() {
        this.bookingStatus = BookingStatus.CANCELLED;
    }

    public Long getId() { return id; }
    public String getTrackingNumber() { return trackingNumber; }
    public String getOwnerUsername() { return ownerUsername; }
    public String getSenderName() { return senderName; }
    public String getSenderPhone() { return senderPhone; }
    public String getReceiverName() { return receiverName; }
    public String getReceiverPhone() { return receiverPhone; }
    public String getReceiverAddress() { return receiverAddress; }
    public String getOrigin() { return origin; }
    public String getDestination() { return destination; }
    public double getWeightKg() { return weightKg; }
    public String getPackageDescription() { return packageDescription; }
    public ServiceType getServiceType() { return serviceType; }
    public BigDecimal getPrice() { return price; }
    public BookingStatus getBookingStatus() { return bookingStatus; }
    public Instant getCreatedAt() { return createdAt; }
}
