package com.swiftdispatch.tracking.client;

import com.swiftdispatch.tracking.dto.NotificationRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/** Last link of the chain Shipment -> Tracking -> Notification, resolved via Eureka. */
@FeignClient(name = "notification-service")
public interface NotificationClient {

    @PostMapping("/internal/notifications")
    void send(@RequestBody NotificationRequest request);
}
