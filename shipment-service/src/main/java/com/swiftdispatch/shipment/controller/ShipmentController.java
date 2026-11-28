package com.swiftdispatch.shipment.controller;

import com.swiftdispatch.shipment.dto.BookShipmentRequest;
import com.swiftdispatch.shipment.dto.QuoteResponse;
import com.swiftdispatch.shipment.dto.ShipmentResponse;
import com.swiftdispatch.shipment.model.ServiceType;
import com.swiftdispatch.shipment.service.ShipmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Customer-facing booking API, reached only through the API Gateway, which validates the JWT
 * and forwards the caller identity in X-User-Name / X-User-Role.
 */
@RestController
@RequestMapping("/api/shipments")
public class ShipmentController {

    static final String USER = "X-User-Name";
    static final String ROLE = "X-User-Role";

    private final ShipmentService service;

    public ShipmentController(ShipmentService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ShipmentResponse book(@Valid @RequestBody BookShipmentRequest request,
                                 @RequestHeader(USER) String username) {
        return service.book(request, username);
    }

    @GetMapping
    public List<ShipmentResponse> list(@RequestHeader(USER) String username,
                                       @RequestHeader(value = ROLE, defaultValue = "CUSTOMER") String role) {
        return service.list(username, isAdmin(role));
    }

    @GetMapping("/quote")
    public QuoteResponse quote(@RequestParam double weightKg,
                               @RequestParam(defaultValue = "STANDARD") ServiceType serviceType) {
        return service.quote(weightKg, serviceType);
    }

    @GetMapping("/{trackingNumber}")
    public ShipmentResponse get(@PathVariable String trackingNumber,
                                @RequestHeader(USER) String username,
                                @RequestHeader(value = ROLE, defaultValue = "CUSTOMER") String role) {
        return service.get(trackingNumber, username, isAdmin(role));
    }

    @PostMapping("/{trackingNumber}/cancel")
    public ShipmentResponse cancel(@PathVariable String trackingNumber,
                                   @RequestHeader(USER) String username,
                                   @RequestHeader(value = ROLE, defaultValue = "CUSTOMER") String role) {
        return service.cancel(trackingNumber, username, isAdmin(role));
    }

    private static boolean isAdmin(String role) {
        return "ADMIN".equalsIgnoreCase(role);
    }
}
