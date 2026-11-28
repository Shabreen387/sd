package com.swiftdispatch.tracking.engine;

import com.swiftdispatch.tracking.model.TrackingStatus;

import java.time.Duration;

/**
 * Deterministic state machine for the simulated courier journey:
 * BOOKED -> PICKED_UP -> IN_TRANSIT (checkpoint 1..N) -> OUT_FOR_DELIVERY -> DELIVERED.
 */
public class ProgressEngine {

    /** Number of in-transit checkpoints: roughly one per 150 km, 3..10, fewer for express. */
    public int transitSteps(double distanceKm, boolean express) {
        int steps = (int) Math.round(distanceKm / 150.0);
        steps = Math.max(3, Math.min(10, steps));
        if (express) {
            steps = Math.max(2, (int) Math.ceil(steps * 0.6));
        }
        return steps;
    }

    /** Promised delivery window used for the ETA shown to customers. */
    public Duration promisedTransitTime(double distanceKm, boolean express) {
        double days = 1 + distanceKm / 600.0;
        if (express) {
            days = Math.max(1, days * 0.5);
        }
        return Duration.ofHours(Math.round(days * 24));
    }

    public ProgressState next(ProgressState s) {
        return switch (s.status()) {
            case BOOKED -> new ProgressState(TrackingStatus.PICKED_UP, 0, s.totalSteps());
            case PICKED_UP -> new ProgressState(TrackingStatus.IN_TRANSIT, 1, s.totalSteps());
            case IN_TRANSIT -> s.step() < s.totalSteps()
                    ? new ProgressState(TrackingStatus.IN_TRANSIT, s.step() + 1, s.totalSteps())
                    : new ProgressState(TrackingStatus.OUT_FOR_DELIVERY, s.totalSteps(), s.totalSteps());
            case OUT_FOR_DELIVERY -> new ProgressState(TrackingStatus.DELIVERED, s.totalSteps(), s.totalSteps());
            case DELIVERED, CANCELLED -> s;
        };
    }

    /** Percentage complete, for progress bars. */
    public int progress(ProgressState s) {
        return switch (s.status()) {
            case BOOKED, CANCELLED -> 0;
            case PICKED_UP -> 10;
            case IN_TRANSIT -> 10 + (int) Math.round(75.0 * s.step() / Math.max(1, s.totalSteps()));
            case OUT_FOR_DELIVERY -> 90;
            case DELIVERED -> 100;
        };
    }

    /** Position along the straight-line route for the given state. */
    public GeoPoint position(GeoPoint origin, GeoPoint destination, ProgressState s) {
        return switch (s.status()) {
            case BOOKED, PICKED_UP, CANCELLED -> origin;
            case IN_TRANSIT -> origin.towards(destination, (double) s.step() / (s.totalSteps() + 1));
            case OUT_FOR_DELIVERY, DELIVERED -> destination;
        };
    }

    /** Whether reaching this state is worth a customer alert (avoids one alert per checkpoint). */
    public boolean isMilestone(ProgressState previous, ProgressState current) {
        if (previous.status() != current.status()) {
            return true;
        }
        return current.status() == TrackingStatus.IN_TRANSIT
                && current.step() == (current.totalSteps() + 1) / 2
                && current.totalSteps() >= 3;
    }
}
