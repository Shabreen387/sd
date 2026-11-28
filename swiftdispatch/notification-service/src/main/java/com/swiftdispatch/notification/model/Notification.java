package com.swiftdispatch.notification.model;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "notifications", indexes = @Index(name = "idx_notification_recipient", columnList = "recipient"))
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "recipient", nullable = false, length = 50)
    private String recipient;

    @Column(length = 32)
    private String trackingNumber;

    @Column(nullable = false, length = 30)
    private String type;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, length = 1000)
    private String message;

    /** Channels the alert went out on, e.g. "IN_APP,EMAIL,SMS". */
    @Column(length = 60)
    private String channels;

    @Column(name = "is_read", nullable = false)
    private boolean read;

    @Column(nullable = false)
    private Instant createdAt;

    protected Notification() {
    }

    public Notification(String recipient, String trackingNumber, String type, String title, String message,
                        String channels) {
        this.recipient = recipient;
        this.trackingNumber = trackingNumber;
        this.type = type;
        this.title = title;
        this.message = message;
        this.channels = channels;
        this.createdAt = Instant.now();
    }

    public void markRead() {
        this.read = true;
    }

    public Long getId() { return id; }
    public String getRecipient() { return recipient; }
    public String getTrackingNumber() { return trackingNumber; }
    public String getType() { return type; }
    public String getTitle() { return title; }
    public String getMessage() { return message; }
    public String getChannels() { return channels; }
    public boolean isRead() { return read; }
    public Instant getCreatedAt() { return createdAt; }
}
