package com.swiftdispatch.shipment.service;

import com.swiftdispatch.shipment.client.TrackingClient;
import com.swiftdispatch.shipment.dto.BookShipmentRequest;
import com.swiftdispatch.shipment.dto.TrackingInitRequest;
import com.swiftdispatch.shipment.dto.TrackingSummary;
import com.swiftdispatch.shipment.model.ServiceType;
import com.swiftdispatch.shipment.model.Shipment;
import com.swiftdispatch.shipment.repository.ShipmentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class ShipmentServiceTest {

    private ShipmentRepository repository;
    private TrackingClient trackingClient;
    private ShipmentService service;

    @BeforeEach
    void setUp() {
        repository = mock(ShipmentRepository.class);
        trackingClient = mock(TrackingClient.class);
        TrackingNumberGenerator numbers = mock(TrackingNumberGenerator.class);
        when(numbers.next()).thenReturn("SD261128ABCDEF");
        when(repository.findByTrackingNumber(anyString())).thenReturn(Optional.empty());
        when(repository.save(any(Shipment.class))).thenAnswer(inv -> inv.getArgument(0));
        service = new ShipmentService(repository, trackingClient, new PricingCalculator(), numbers);
    }

    private BookShipmentRequest request(String origin, String destination) {
        return new BookShipmentRequest("Asha", "+91 98765 43210", "Ravi", "+91 91234 56789", "12 MG Road",
                origin, destination, 2.0, "Books", ServiceType.EXPRESS);
    }

    @Test
    void bookingSavesShipmentAndInitialisesTracking() {
        when(trackingClient.initTracking(any())).thenReturn(
                new TrackingSummary("SD261128ABCDEF", "BOOKED", "Mumbai", 0, "2026-11-30T10:00:00Z", null));

        var response = service.book(request("Mumbai", "Delhi"), "asha");

        assertThat(response.trackingNumber()).isEqualTo("SD261128ABCDEF");
        assertThat(response.liveStatus()).isEqualTo("BOOKED");
        assertThat(response.price()).isEqualByComparingTo(new BigDecimal("144.00"));

        ArgumentCaptor<TrackingInitRequest> captor = ArgumentCaptor.forClass(TrackingInitRequest.class);
        verify(trackingClient).initTracking(captor.capture());
        assertThat(captor.getValue().ownerUsername()).isEqualTo("asha");
        assertThat(captor.getValue().serviceType()).isEqualTo("EXPRESS");
        assertThat(captor.getValue().destination()).isEqualTo("Delhi");
    }

    @Test
    void bookingFailsWith503WhenTrackingIsDown() {
        when(trackingClient.initTracking(any())).thenThrow(new RuntimeException("connection refused"));

        assertThatThrownBy(() -> service.book(request("Mumbai", "Delhi"), "asha"))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));
    }

    @Test
    void bookingRejectsSameOriginAndDestination() {
        assertThatThrownBy(() -> service.book(request("Pune", " pune "), "asha"))
                .isInstanceOf(ResponseStatusException.class);
        verifyNoInteractions(trackingClient);
    }

    @Test
    void customerCannotViewAnotherCustomersShipment() {
        Shipment other = shipment("SD1", "someone-else");
        when(repository.findByTrackingNumber("SD1")).thenReturn(Optional.of(other));

        assertThatThrownBy(() -> service.get("SD1", "asha", false))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void adminCanViewAnyShipmentAndLiveStatusIsMerged() {
        when(repository.findByTrackingNumber("SD1")).thenReturn(Optional.of(shipment("SD1", "someone-else")));
        when(trackingClient.getSummary("SD1")).thenReturn(new TrackingSummary("SD1", "IN_TRANSIT", "Nagpur", 50, null, null));

        var response = service.get("SD1", "admin", true);

        assertThat(response.liveStatus()).isEqualTo("IN_TRANSIT");
        assertThat(response.currentLocation()).isEqualTo("Nagpur");
    }

    @Test
    void listStillWorksWhenTrackingIsDown() {
        when(repository.findByOwnerUsernameOrderByCreatedAtDesc("asha")).thenReturn(List.of(shipment("SD1", "asha")));
        when(trackingClient.getSummaries(any())).thenThrow(new RuntimeException("down"));

        var list = service.list("asha", false);

        assertThat(list).hasSize(1);
        assertThat(list.get(0).liveStatus()).isEqualTo("UNKNOWN");
    }

    @Test
    void cancelOnlyAllowedBeforePickup() {
        when(repository.findByTrackingNumber("SD1")).thenReturn(Optional.of(shipment("SD1", "asha")));
        when(trackingClient.getSummary("SD1")).thenReturn(new TrackingSummary("SD1", "IN_TRANSIT", "x", 40, null, null));

        assertThatThrownBy(() -> service.cancel("SD1", "asha", false))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
        verify(trackingClient, never()).cancel(anyString());
    }

    @Test
    void cancelBeforePickupCancelsTrackingToo() {
        when(repository.findByTrackingNumber("SD1")).thenReturn(Optional.of(shipment("SD1", "asha")));
        when(trackingClient.getSummary("SD1")).thenReturn(new TrackingSummary("SD1", "BOOKED", "Mumbai", 0, null, null));
        when(trackingClient.cancel("SD1")).thenReturn(new TrackingSummary("SD1", "CANCELLED", "Mumbai", 0, null, null));

        var response = service.cancel("SD1", "asha", false);

        assertThat(response.bookingStatus()).isEqualTo("CANCELLED");
        assertThat(response.liveStatus()).isEqualTo("CANCELLED");
    }

    private Shipment shipment(String tn, String owner) {
        return new Shipment(tn, owner, "S", "1234567", "R", "7654321", null, "Mumbai", "Delhi",
                1.0, null, ServiceType.STANDARD, new BigDecimal("78.00"));
    }
}
