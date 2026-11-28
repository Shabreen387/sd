package com.swiftdispatch.tracking.service;

import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Stands in for courier GPS/scanner feeds: periodically moves every active shipment to its next
 * checkpoint. With several tracking-service replicas, ShedLock ensures only one runs each tick.
 */
@Component
@ConditionalOnProperty(name = "tracking.simulator.enabled", havingValue = "true", matchIfMissing = true)
public class TrackingSimulator {

    private static final Logger log = LoggerFactory.getLogger(TrackingSimulator.class);

    private final TrackingService trackingService;
    private final Duration stepInterval;

    public TrackingSimulator(TrackingService trackingService,
                             @Value("${tracking.simulator.step-interval-seconds:15}") long stepIntervalSeconds) {
        this.trackingService = trackingService;
        this.stepInterval = Duration.ofSeconds(stepIntervalSeconds);
    }

    @Scheduled(fixedDelayString = "${tracking.simulator.tick-ms:5000}",
            initialDelayString = "${tracking.simulator.initial-delay-ms:10000}")
    @SchedulerLock(name = "tracking-simulator", lockAtMostFor = "PT2M", lockAtLeastFor = "PT1S")
    public void tick() {
        List<String> due = trackingService.dueForUpdate(Instant.now().minus(stepInterval));
        int moved = 0;
        for (String trackingNumber : due) {
            try {
                trackingService.advance(trackingNumber, TrackingService.SYSTEM);
                moved++;
            } catch (RuntimeException e) {
                // e.g. a dispatcher updated it concurrently (optimistic lock) - retry next tick
                log.debug("Skipped {} this tick: {}", trackingNumber, e.getMessage());
            }
        }
        if (moved > 0) {
            log.info("Simulator advanced {} shipment(s)", moved);
        }
    }
}
