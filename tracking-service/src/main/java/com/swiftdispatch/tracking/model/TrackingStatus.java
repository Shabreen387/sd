package com.swiftdispatch.tracking.model;

import java.util.EnumSet;
import java.util.Set;

public enum TrackingStatus {
    BOOKED,
    PICKED_UP,
    IN_TRANSIT,
    OUT_FOR_DELIVERY,
    DELIVERED,
    CANCELLED;

    public static final Set<TrackingStatus> ACTIVE = EnumSet.of(BOOKED, PICKED_UP, IN_TRANSIT, OUT_FOR_DELIVERY);

    public boolean isTerminal() {
        return this == DELIVERED || this == CANCELLED;
    }
}
