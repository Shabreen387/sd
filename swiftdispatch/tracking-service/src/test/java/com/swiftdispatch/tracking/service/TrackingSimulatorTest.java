package com.swiftdispatch.tracking.service;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class TrackingSimulatorTest {

    @Test
    void tickAdvancesEveryDueShipmentAndSurvivesFailures() {
        TrackingService service = mock(TrackingService.class);
        when(service.dueForUpdate(any())).thenReturn(List.of("A", "B", "C"));
        when(service.advance("B", TrackingService.SYSTEM)).thenThrow(new RuntimeException("optimistic lock"));

        new TrackingSimulator(service, 15).tick();

        verify(service).advance("A", TrackingService.SYSTEM);
        verify(service).advance("B", TrackingService.SYSTEM);
        verify(service).advance("C", TrackingService.SYSTEM);
    }
}
