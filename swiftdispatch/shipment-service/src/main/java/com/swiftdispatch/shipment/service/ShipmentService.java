package com.swiftdispatch.shipment.service;

import com.swiftdispatch.shipment.client.TrackingClient;
import com.swiftdispatch.shipment.dto.*;
import com.swiftdispatch.shipment.model.BookingStatus;
import com.swiftdispatch.shipment.model.ServiceType;
import com.swiftdispatch.shipment.model.Shipment;
import com.swiftdispatch.shipment.repository.ShipmentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ShipmentService {

    private static final Logger log = LoggerFactory.getLogger(ShipmentService.class);

    private final ShipmentRepository repository;
    private final TrackingClient trackingClient;
    private final PricingCalculator pricing;
    private final TrackingNumberGenerator numbers;

    public ShipmentService(ShipmentRepository repository, TrackingClient trackingClient,
                           PricingCalculator pricing, TrackingNumberGenerator numbers) {
        this.repository = repository;
        this.trackingClient = trackingClient;
        this.pricing = pricing;
        this.numbers = numbers;
    }

    /**
     * Books a shipment and starts its tracking lifecycle. Step one of the chain
     * Shipment -> Tracking -> Notification: if the Tracking Service cannot be reached the
     * transaction rolls back, so no shipment exists without a tracking record.
     */
    @Transactional
    public ShipmentResponse book(BookShipmentRequest request, String username) {
        if (request.origin().trim().equalsIgnoreCase(request.destination().trim())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Origin and destination must be different");
        }
        ServiceType type = request.serviceType() == null ? ServiceType.STANDARD : request.serviceType();
        String trackingNumber = uniqueTrackingNumber();

        Shipment shipment = repository.save(new Shipment(
                trackingNumber, username,
                request.senderName().trim(), request.senderPhone().trim(),
                request.receiverName().trim(), request.receiverPhone().trim(), request.receiverAddress(),
                request.origin().trim(), request.destination().trim(),
                request.weightKg(), request.packageDescription(),
                type, pricing.price(request.weightKg(), type)));

        TrackingSummary tracking;
        try {
            tracking = trackingClient.initTracking(new TrackingInitRequest(
                    trackingNumber, username, shipment.getOrigin(), shipment.getDestination(),
                    type.name(), shipment.getReceiverName(), shipment.getReceiverPhone()));
        } catch (RuntimeException e) {
            log.error("Tracking init failed for {}: {}", trackingNumber, e.getMessage());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Tracking service is unavailable, booking was not saved. Please retry.");
        }
        log.info("Booked shipment {} for {} ({} -> {})", trackingNumber, username,
                shipment.getOrigin(), shipment.getDestination());
        return ShipmentResponse.from(shipment, tracking);
    }

    @Transactional(readOnly = true)
    public List<ShipmentResponse> list(String username, boolean admin) {
        List<Shipment> shipments = admin
                ? repository.findAllByOrderByCreatedAtDesc()
                : repository.findByOwnerUsernameOrderByCreatedAtDesc(username);
        if (shipments.isEmpty()) {
            return List.of();
        }
        Map<String, TrackingSummary> live = fetchSummaries(shipments);
        return shipments.stream()
                .map(s -> ShipmentResponse.from(s, live.get(s.getTrackingNumber())))
                .toList();
    }

    @Transactional(readOnly = true)
    public ShipmentResponse get(String trackingNumber, String username, boolean admin) {
        Shipment shipment = findAuthorized(trackingNumber, username, admin);
        return ShipmentResponse.from(shipment, fetchSummary(trackingNumber));
    }

    @Transactional
    public ShipmentResponse cancel(String trackingNumber, String username, boolean admin) {
        Shipment shipment = findAuthorized(trackingNumber, username, admin);
        if (shipment.getBookingStatus() == BookingStatus.CANCELLED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Shipment is already cancelled");
        }
        TrackingSummary current = fetchSummary(trackingNumber);
        if (!"BOOKED".equals(current.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Only shipments that have not been picked up can be cancelled (current status: "
                            + current.status() + ")");
        }
        TrackingSummary updated;
        try {
            updated = trackingClient.cancel(trackingNumber);
        } catch (RuntimeException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Could not cancel tracking, try again");
        }
        shipment.cancel();
        return ShipmentResponse.from(repository.save(shipment), updated);
    }

    public QuoteResponse quote(double weightKg, ServiceType type) {
        if (weightKg <= 0 || weightKg > 500) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Weight must be between 0 and 500 kg");
        }
        return new QuoteResponse(weightKg, type.name(), pricing.price(weightKg, type), "INR");
    }

    private Shipment findAuthorized(String trackingNumber, String username, boolean admin) {
        Shipment shipment = repository.findByTrackingNumber(trackingNumber)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Shipment not found"));
        if (!admin && !shipment.getOwnerUsername().equals(username)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This shipment belongs to another customer");
        }
        return shipment;
    }

    private TrackingSummary fetchSummary(String trackingNumber) {
        try {
            return trackingClient.getSummary(trackingNumber);
        } catch (RuntimeException e) {
            log.warn("Tracking summary unavailable for {}: {}", trackingNumber, e.getMessage());
            return TrackingSummary.unavailable(trackingNumber);
        }
    }

    private Map<String, TrackingSummary> fetchSummaries(List<Shipment> shipments) {
        try {
            return trackingClient.getSummaries(shipments.stream().map(Shipment::getTrackingNumber).toList())
                    .stream()
                    .collect(Collectors.toMap(TrackingSummary::trackingNumber, Function.identity(), (a, b) -> a));
        } catch (RuntimeException e) {
            log.warn("Tracking summaries unavailable: {}", e.getMessage());
            return Map.of();
        }
    }

    private String uniqueTrackingNumber() {
        for (int attempt = 0; attempt < 5; attempt++) {
            String candidate = numbers.next();
            if (repository.findByTrackingNumber(candidate).isEmpty()) {
                return candidate;
            }
        }
        throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not allocate tracking number");
    }
}
