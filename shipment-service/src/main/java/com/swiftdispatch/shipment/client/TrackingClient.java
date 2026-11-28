package com.swiftdispatch.shipment.client;

import com.swiftdispatch.shipment.dto.TrackingInitRequest;
import com.swiftdispatch.shipment.dto.TrackingSummary;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

/**
 * Service-to-service client for the Tracking Service. The name is resolved through Eureka and
 * calls are spread across all registered tracking-service instances by Spring Cloud LoadBalancer.
 * These /internal endpoints are not routed by the API Gateway.
 */
@FeignClient(name = "tracking-service")
public interface TrackingClient {

    @PostMapping("/internal/tracking")
    TrackingSummary initTracking(@RequestBody TrackingInitRequest request);

    @GetMapping("/internal/tracking/{trackingNumber}/summary")
    TrackingSummary getSummary(@PathVariable("trackingNumber") String trackingNumber);

    @PostMapping("/internal/tracking/summaries")
    List<TrackingSummary> getSummaries(@RequestBody List<String> trackingNumbers);

    @PostMapping("/internal/tracking/{trackingNumber}/cancel")
    TrackingSummary cancel(@PathVariable("trackingNumber") String trackingNumber);
}
