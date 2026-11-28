package com.swiftdispatch.tracking.engine;

import com.swiftdispatch.tracking.model.TrackingStatus;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ProgressEngineTest {

    private final ProgressEngine engine = new ProgressEngine();

    @Test
    void fullLifecycleVisitsEveryStageInOrder() {
        ProgressState s = new ProgressState(TrackingStatus.BOOKED, 0, 3);
        List<TrackingStatus> seen = new ArrayList<>();
        while (s.status() != TrackingStatus.DELIVERED) {
            s = engine.next(s);
            seen.add(s.status());
        }
        assertThat(seen).containsExactly(
                TrackingStatus.PICKED_UP,
                TrackingStatus.IN_TRANSIT, TrackingStatus.IN_TRANSIT, TrackingStatus.IN_TRANSIT,
                TrackingStatus.OUT_FOR_DELIVERY,
                TrackingStatus.DELIVERED);
    }

    @Test
    void terminalStatesDoNotMove() {
        var delivered = new ProgressState(TrackingStatus.DELIVERED, 3, 3);
        var cancelled = new ProgressState(TrackingStatus.CANCELLED, 0, 3);
        assertThat(engine.next(delivered)).isEqualTo(delivered);
        assertThat(engine.next(cancelled)).isEqualTo(cancelled);
    }

    @Test
    void progressIncreasesMonotonically() {
        ProgressState s = new ProgressState(TrackingStatus.BOOKED, 0, 6);
        int last = engine.progress(s);
        while (s.status() != TrackingStatus.DELIVERED) {
            s = engine.next(s);
            int p = engine.progress(s);
            assertThat(p).isGreaterThanOrEqualTo(last);
            last = p;
        }
        assertThat(last).isEqualTo(100);
    }

    @Test
    void transitPositionLiesBetweenOriginAndDestination() {
        GeoPoint a = new GeoPoint(19.0, 72.0);
        GeoPoint b = new GeoPoint(29.0, 77.0);
        GeoPoint mid = engine.position(a, b, new ProgressState(TrackingStatus.IN_TRANSIT, 2, 3));
        assertThat(mid.lat()).isBetween(19.0, 29.0);
        assertThat(mid.lng()).isBetween(72.0, 77.0);
        assertThat(engine.position(a, b, new ProgressState(TrackingStatus.DELIVERED, 3, 3))).isEqualTo(b);
    }

    @Test
    void expressHasFewerCheckpointsAndShorterPromise() {
        assertThat(engine.transitSteps(1200, true)).isLessThan(engine.transitSteps(1200, false));
        assertThat(engine.promisedTransitTime(1200, true)).isLessThan(engine.promisedTransitTime(1200, false));
        assertThat(engine.transitSteps(10, false)).isEqualTo(3);
        assertThat(engine.transitSteps(10_000, false)).isEqualTo(10);
    }

    @Test
    void milestonesAreStatusChangesPlusHalfway() {
        var t1 = new ProgressState(TrackingStatus.IN_TRANSIT, 1, 6);
        var t2 = new ProgressState(TrackingStatus.IN_TRANSIT, 2, 6);
        var t3 = new ProgressState(TrackingStatus.IN_TRANSIT, 3, 6);
        assertThat(engine.isMilestone(new ProgressState(TrackingStatus.PICKED_UP, 0, 6), t1)).isTrue();
        assertThat(engine.isMilestone(t1, t2)).isFalse();
        assertThat(engine.isMilestone(t2, t3)).isTrue();
    }
}
