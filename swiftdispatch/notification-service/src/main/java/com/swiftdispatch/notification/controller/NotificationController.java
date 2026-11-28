package com.swiftdispatch.notification.controller;

import com.swiftdispatch.notification.dto.NotificationResponse;
import com.swiftdispatch.notification.service.NotificationService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** The signed-in customer's alert inbox (through the API Gateway). */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private static final String USER = "X-User-Name";

    private final NotificationService service;

    public NotificationController(NotificationService service) {
        this.service = service;
    }

    @GetMapping
    public List<NotificationResponse> list(@RequestHeader(USER) String username,
                                           @RequestParam(required = false) String trackingNumber,
                                           @RequestParam(defaultValue = "50") int limit) {
        return service.list(username, trackingNumber, limit);
    }

    @GetMapping("/unread-count")
    public Map<String, Long> unreadCount(@RequestHeader(USER) String username) {
        return Map.of("unread", service.unreadCount(username));
    }

    @PutMapping("/{id}/read")
    public NotificationResponse markRead(@PathVariable Long id, @RequestHeader(USER) String username) {
        return service.markRead(id, username);
    }

    @PutMapping("/read-all")
    public Map<String, Integer> markAllRead(@RequestHeader(USER) String username) {
        return Map.of("updated", service.markAllRead(username));
    }
}
