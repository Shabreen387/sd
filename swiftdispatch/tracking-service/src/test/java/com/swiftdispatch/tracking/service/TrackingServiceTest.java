package com.swiftdispatch.tracking.service;

import com.swiftdispatch.tracking.dto.StatusUpdateRequest;
import com.swiftdispatch.tracking.dto.TrackingInitRequest;
import com.swiftdispatch.tracking.engine.CityDirectory;
import com.swiftdispatch.tracking.engine.ProgressEngine;
import com.swiftdispatch.tracking.model.TrackingEvent;
import com.swiftdispatch.tracking.model.TrackingRecord;
import com.swiftdispatch.tracking.model.TrackingStatus;
import com.swiftdispatch.tracking.repository.TrackingEventRepository;
import com.swiftdispatch.tracking.repository.TrackingRecordRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class TrackingServiceTest {

    private TrackingRecordRepository records;
    private TrackingEventRepository events;
    private NotificationPublisher publisher;
    private TrackingService service;

    @BeforeEach
    void setUp() {
        records = mock(TrackingRecordRepository.class);
        events = mock(TrackingEventRepository.class);
        publisher = mock(NotificationPublisher.class);
        when(records.save(any(TrackingRecord.class))).thenAnswer(inv -> inv.getArgument(0));
        when(events.save(any(TrackingEvent.class))).thenAnswer(inv -> inv.getArgument(0));
        when(events.findByTrackingNumberOrderByOccurredAtAscIdAsc(anyString())).thenReturn(List.of());
        service = new TrackingService(records, events, publisher, new CityDirectory(), new ProgressEngine());
    }

    private TrackingRecord record(TrackingStatus status, int step) {
        TrackingRecord r = new TrackingRecord("SD1", "asha", "Mumbai", "Delhi", 19.07, 72.87, 28.70, 77.10,
                1150, 4, "STANDARD", "Ravi", "999", Instant.now().plusSeconds(3600));
        if (status != TrackingStatus.BOOKED) {
            r.moveTo(status, step, 19.07, 72.87, "x");
        }
        when(records.findByTrackingNumber("SD1")).thenReturn(Optional.of(r));
        return r;
    }

    @Test
    void initCreatesBookedRecordAndNotifiesCustomer() {
        when(records.findByTrackingNumber("SD9")).thenReturn(Optional.empty());

        var summary = service.init(new TrackingInitRequest("SD9", "asha", "mumbai", "delhi", "EXPRESS", "Ravi", "999"));

        assertThat(summary.status()).isEqualTo("BOOKED");
        assertThat(summary.currentLocation()).isEqualTo("Mumbai");
        verify(records).save(argThat(r -> r.getDistanceKm() > 1000 && r.getServiceType().equals("EXPRESS")));
        verify(events).save(argThat(e -> e.getStatus() == TrackingStatus.BOOKED));
        verify(publisher).publish(any(TrackingRecord.class), isNull());
    }

    @Test
    void initIsIdempotent() {
        record(TrackingStatus.BOOKED, 0);

        service.init(new TrackingInitRequest("SD1", "asha", "Mumbai", "Delhi", null, null, null));

        verify(records, never()).save(any());
        verifyNoInteractions(publisher);
    }

    @Test
    void advanceMovesToNextCheckpointAndRecordsEvent() {
        TrackingRecord r = record(TrackingStatus.PICKED_UP, 0);

        var details = service.advance("SD1", "SYSTEM");

        assertThat(r.getStatus()).isEqualTo(TrackingStatus.IN_TRANSIT);
        assertThat(r.getCurrentStep()).isEqualTo(1);
        assertThat(r.getCurrentLocation()).startsWith("near ");
        assertThat(details.progress()).isGreaterThan(10);
        verify(events).save(argThat(e -> e.getStatus() == TrackingStatus.IN_TRANSIT));
        verify(publisher).publish(r, null); // status changed -> milestone alert
    }

    @Test
    void routineCheckpointDoesNotSpamNotifications() {
        record(TrackingStatus.IN_TRANSIT, 2); // 2 -> 3 of 4 is not the halfway step

        service.advance("SD1", "SYSTEM");

        verifyNoInteractions(publisher);
    }

    @Test
    void deliveredShipmentCannotAdvance() {
        record(TrackingStatus.DELIVERED, 4);

        assertThatThrownBy(() -> service.advance("SD1", "SYSTEM"))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void manualUpdateToKnownCityUsesItsCoordinates() {
        TrackingRecord r = record(TrackingStatus.IN_TRANSIT, 1);

        service.updateStatus("SD1", new StatusUpdateRequest(TrackingStatus.IN_TRANSIT, "Indore", "Weather delay"), "admin");

        assertThat(r.getCurrentLocation()).isEqualTo("Indore");
        assertThat(r.getCurrentLat()).isEqualTo(22.7196);
        verify(publisher).publish(r, "Weather delay");
    }

    @Test
    void cancelOnlyBeforePickup() {
        record(TrackingStatus.IN_TRANSIT, 1);
        assertThatThrownBy(() -> service.cancel("SD1")).isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void unknownTrackingNumberIs404() {
        when(records.findByTrackingNumber("NOPE")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.details("NOPE"))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }
}
