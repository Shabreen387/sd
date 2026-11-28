package com.swiftdispatch.tracking.controller;

import com.swiftdispatch.tracking.dto.TrackingInitRequest;
import com.swiftdispatch.tracking.dto.TrackingSummary;
import com.swiftdispatch.tracking.service.TrackingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Service-to-service endpoints used by the Shipment Service via Feign + Eureka.
 * The API Gateway has no route to /internal/**, so clients cannot reach these.
 */
@RestController
@RequestMapping("/internal/tracking")
public class InternalTrackingController {

    private final TrackingService service;

    public InternalTrackingController(TrackingService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TrackingSummary init(@Valid @RequestBody TrackingInitRequest request) {
        return service.init(request);
    }

    @GetMapping("/{trackingNumber}/summary")
    public TrackingSummary summary(@PathVariable String trackingNumber) {
        return service.summary(trackingNumber);
    }

    @PostMapping("/summaries")
    public List<TrackingSummary> summaries(@RequestBody List<String> trackingNumbers) {
        return service.summaries(trackingNumbers);
    }

    @PostMapping("/{trackingNumber}/cancel")
    public TrackingSummary cancel(@PathVariable String trackingNumber) {
        return service.cancel(trackingNumber);
    }
}
