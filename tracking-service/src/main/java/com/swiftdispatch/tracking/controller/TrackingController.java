package com.swiftdispatch.tracking.controller;

import com.swiftdispatch.tracking.dto.CityInfo;
import com.swiftdispatch.tracking.dto.StatusUpdateRequest;
import com.swiftdispatch.tracking.dto.TrackingDetails;
import com.swiftdispatch.tracking.service.TrackingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/** Public tracking API (through the API Gateway; JWT already validated there). */
@RestController
@RequestMapping("/api/tracking")
public class TrackingController {

    private final TrackingService service;

    public TrackingController(TrackingService service) {
        this.service = service;
    }

    @GetMapping("/{trackingNumber}")
    public TrackingDetails track(@PathVariable String trackingNumber,
                                 @RequestHeader("X-User-Name") String username) {
        return service.details(trackingNumber.trim().toUpperCase());
    }

    @GetMapping("/cities")
    public List<CityInfo> cities() {
        return service.knownCities();
    }

    @PutMapping("/{trackingNumber}/status")
    public TrackingDetails updateStatus(@PathVariable String trackingNumber,
                                        @Valid @RequestBody StatusUpdateRequest request,
                                        @RequestHeader("X-User-Name") String username,
                                        @RequestHeader(value = "X-User-Role", defaultValue = "CUSTOMER") String role) {
        requireAdmin(role);
        return service.updateStatus(trackingNumber, request, username);
    }

    @PostMapping("/{trackingNumber}/advance")
    public TrackingDetails advance(@PathVariable String trackingNumber,
                                   @RequestHeader("X-User-Name") String username,
                                   @RequestHeader(value = "X-User-Role", defaultValue = "CUSTOMER") String role) {
        requireAdmin(role);
        return service.advance(trackingNumber, username);
    }

    private static void requireAdmin(String role) {
        if (!"ADMIN".equalsIgnoreCase(role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Dispatcher (ADMIN) role required");
        }
    }
}
