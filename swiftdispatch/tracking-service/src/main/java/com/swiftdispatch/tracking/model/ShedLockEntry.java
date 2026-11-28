package com.swiftdispatch.tracking.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * Maps ShedLock's lock table so Hibernate creates it on every database. ShedLock makes sure
 * only one tracking-service replica runs the location simulator at a time.
 */
@Entity
@Table(name = "shedlock")
public class ShedLockEntry {

    @Id
    @Column(name = "name", length = 64)
    private String name;

    @Column(name = "lock_until", nullable = false)
    private LocalDateTime lockUntil;

    @Column(name = "locked_at", nullable = false)
    private LocalDateTime lockedAt;

    @Column(name = "locked_by", nullable = false)
    private String lockedBy;

    protected ShedLockEntry() {
    }
}
