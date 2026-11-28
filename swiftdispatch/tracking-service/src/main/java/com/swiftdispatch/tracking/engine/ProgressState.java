package com.swiftdispatch.tracking.engine;

import com.swiftdispatch.tracking.model.TrackingStatus;

/** Where a shipment is in its lifecycle: status plus checkpoint index while in transit. */
public record ProgressState(TrackingStatus status, int step, int totalSteps) {
}
