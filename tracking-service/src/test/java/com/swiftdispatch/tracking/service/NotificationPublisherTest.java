package com.swiftdispatch.tracking.service;

import com.swiftdispatch.tracking.client.NotificationClient;
import com.swiftdispatch.tracking.model.TrackingRecord;
import com.swiftdispatch.tracking.model.TrackingStatus;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

class NotificationPublisherTest {

    private TrackingRecord record() {
        return new TrackingRecord("SD1", "asha", "Mumbai", "Delhi", 0, 0, 1, 1, 100, 3, "STANDARD",
                "Ravi", "999", Instant.now());
    }

    @Test
    void sendsAlertToShipmentOwner() {
        NotificationClient client = mock(NotificationClient.class);
        TrackingRecord r = record();
        r.moveTo(TrackingStatus.OUT_FOR_DELIVERY, 3, 1, 1, "Delhi delivery centre");

        new NotificationPublisher(client).publish(r, null);

        verify(client).send(argThat(n -> n.recipient().equals("asha")
                && n.type().equals("OUT_FOR_DELIVERY")
                && n.message().contains("Ravi")));
    }

    @Test
    void notificationOutageDoesNotBreakTracking() {
        NotificationClient client = mock(NotificationClient.class);
        doThrow(new RuntimeException("503")).when(client).send(any());

        assertThatCode(() -> new NotificationPublisher(client).publish(record(), null)).doesNotThrowAnyException();
    }
}
