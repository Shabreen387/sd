package com.swiftdispatch.notification.controller;

import com.swiftdispatch.notification.dto.NotificationRequest;
import com.swiftdispatch.notification.dto.NotificationResponse;
import com.swiftdispatch.notification.service.NotificationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** Called by the Tracking Service (Feign via Eureka). Not exposed through the API Gateway. */
@RestController
@RequestMapping("/internal/notifications")
public class InternalNotificationController {

    private final NotificationService service;

    public InternalNotificationController(NotificationService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public NotificationResponse create(@Valid @RequestBody NotificationRequest request) {
        return service.create(request);
    }
}
