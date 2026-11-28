package com.swiftdispatch.tracking.service;

import com.swiftdispatch.tracking.dto.*;
import com.swiftdispatch.tracking.engine.CityDirectory;
import com.swiftdispatch.tracking.engine.GeoPoint;
import com.swiftdispatch.tracking.engine.ProgressEngine;
import com.swiftdispatch.tracking.engine.ProgressState;
import com.swiftdispatch.tracking.model.TrackingEvent;
import com.swiftdispatch.tracking.model.TrackingRecord;
import com.swiftdispatch.tracking.model.TrackingStatus;
import com.swiftdispatch.tracking.repository.TrackingEventRepository;
import com.swiftdispatch.tracking.repository.TrackingRecordRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

@Service
public class TrackingService {

    private static final Logger log = LoggerFactory.getLogger(TrackingService.class);
    public static final String SYSTEM = "SYSTEM";

    private final TrackingRecordRepository records;
    private final TrackingEventRepository events;
    private final NotificationPublisher notifications;
    private final CityDirectory cities;
    private final ProgressEngine engine;

    public TrackingService(TrackingRecordRepository records, TrackingEventRepository events,
                           NotificationPublisher notifications, CityDirectory cities, ProgressEngine engine) {
        this.records = records;
        this.events = events;
        this.notifications = notifications;
        this.cities = cities;
        this.engine = engine;
    }

    /** Called by the Shipment Service right after booking. Idempotent per tracking number. */
    @Transactional
    public TrackingSummary init(TrackingInitRequest request) {
        var existing = records.findByTrackingNumber(request.trackingNumber());
        if (existing.isPresent()) {
            return summary(existing.get());
        }
        String origin = cities.displayName(request.origin());
        String destination = cities.displayName(request.destination());
        GeoPoint from = cities.resolve(origin);
        GeoPoint to = cities.resolve(destination);
        double km = Math.round(from.distanceKm(to) * 10) / 10.0;
        boolean express = "EXPRESS".equalsIgnoreCase(request.serviceType());

        TrackingRecord record = records.save(new TrackingRecord(
                request.trackingNumber(), request.ownerUsername(), origin, destination,
                from.lat(), from.lng(), to.lat(), to.lng(), km,
                engine.transitSteps(km, express),
                express ? "EXPRESS" : "STANDARD",
                request.receiverName(), request.receiverPhone(),
                Instant.now().plus(engine.promisedTransitTime(km, express))));
        events.save(new TrackingEvent(record.getTrackingNumber(), TrackingStatus.BOOKED, origin,
                from.lat(), from.lng(), "Shipment booked, awaiting pickup in " + origin, SYSTEM));
        notifications.publish(record, null);
        log.info("Tracking started for {} ({} -> {}, {} km, {} checkpoints)", record.getTrackingNumber(),
                origin, destination, km, record.getTotalSteps());
        return summary(record);
    }

    @Transactional(readOnly = true)
    public TrackingDetails details(String trackingNumber) {
        TrackingRecord r = find(trackingNumber);
        List<TrackingDetails.Event> history = events.findByTrackingNumberOrderByOccurredAtAscIdAsc(trackingNumber)
                .stream()
                .map(e -> new TrackingDetails.Event(e.getStatus().name(), e.getLocation(), e.getLatitude(),
                        e.getLongitude(), e.getDescription(), e.getActor(), e.getOccurredAt().toString()))
                .toList();
        return new TrackingDetails(r.getTrackingNumber(), r.getOwnerUsername(), r.getOrigin(), r.getDestination(),
                r.getServiceType(), r.getStatus().name(), engine.progress(state(r)), r.getCurrentLocation(),
                new TrackingDetails.Point(r.getCurrentLat(), r.getCurrentLng()),
                new TrackingDetails.Point(r.getOriginLat(), r.getOriginLng()),
                new TrackingDetails.Point(r.getDestLat(), r.getDestLng()),
                r.getDistanceKm(), r.getCurrentStep(), r.getTotalSteps(),
                str(r.getEstimatedDelivery()), str(r.getLastUpdated()), r.getReceiverName(), history);
    }

    @Transactional(readOnly = true)
    public TrackingSummary summary(String trackingNumber) {
        return summary(find(trackingNumber));
    }

    @Transactional(readOnly = true)
    public List<TrackingSummary> summaries(Collection<String> trackingNumbers) {
        if (trackingNumbers == null || trackingNumbers.isEmpty()) {
            return List.of();
        }
        return records.findByTrackingNumberIn(trackingNumbers).stream().map(this::summary).toList();
    }

    /** Moves a shipment to its next checkpoint. Used by the simulator and by dispatchers. */
    @Transactional
    public TrackingDetails advance(String trackingNumber, String actor) {
        TrackingRecord r = find(trackingNumber);
        if (r.getStatus().isTerminal()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Shipment is already " + r.getStatus());
        }
        ProgressState before = state(r);
        ProgressState after = engine.next(before);
        GeoPoint position = engine.position(origin(r), destination(r), after);
        String location = describe(r, after, position);

        r.moveTo(after.status(), after.step(), position.lat(), position.lng(), location);
        records.save(r);
        events.save(new TrackingEvent(r.getTrackingNumber(), after.status(), location, position.lat(),
                position.lng(), eventText(r, after), actor));
        if (engine.isMilestone(before, after)) {
            notifications.publish(r, null);
        }
        return details(trackingNumber);
    }

    /** Manual override: a dispatcher sets the status and optionally a location label. */
    @Transactional
    public TrackingDetails updateStatus(String trackingNumber, StatusUpdateRequest request, String actor) {
        TrackingRecord r = find(trackingNumber);
        if (r.getStatus().isTerminal()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Shipment is already " + r.getStatus());
        }
        TrackingStatus target = request.status();
        if (target == TrackingStatus.BOOKED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot move a shipment back to BOOKED");
        }
        int step = switch (target) {
            case IN_TRANSIT -> Math.max(1, r.getCurrentStep());
            case OUT_FOR_DELIVERY, DELIVERED -> r.getTotalSteps();
            default -> r.getCurrentStep();
        };
        ProgressState after = new ProgressState(target, step, r.getTotalSteps());
        GeoPoint position = request.location() != null && cities.isKnown(request.location())
                ? cities.resolve(request.location())
                : engine.position(origin(r), destination(r), after);
        String location = request.location() != null && !request.location().isBlank()
                ? request.location().trim()
                : describe(r, after, position);
        boolean changed = target != r.getStatus();

        r.moveTo(target, step, position.lat(), position.lng(), location);
        records.save(r);
        String text = eventText(r, after) + (request.note() != null && !request.note().isBlank()
                ? " (" + request.note().trim() + ")" : "");
        events.save(new TrackingEvent(r.getTrackingNumber(), target, location, position.lat(), position.lng(),
                text, actor));
        if (changed || (request.note() != null && !request.note().isBlank())) {
            notifications.publish(r, request.note());
        }
        return details(trackingNumber);
    }

    @Transactional
    public TrackingSummary cancel(String trackingNumber) {
        TrackingRecord r = find(trackingNumber);
        if (r.getStatus() != TrackingStatus.BOOKED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Only shipments awaiting pickup can be cancelled (current: " + r.getStatus() + ")");
        }
        r.moveTo(TrackingStatus.CANCELLED, 0, r.getOriginLat(), r.getOriginLng(), r.getOrigin());
        records.save(r);
        events.save(new TrackingEvent(trackingNumber, TrackingStatus.CANCELLED, r.getOrigin(), r.getOriginLat(),
                r.getOriginLng(), "Shipment cancelled by customer", r.getOwnerUsername()));
        notifications.publish(r, null);
        return summary(r);
    }

    /** Active shipments whose last update is older than the cutoff. */
    @Transactional(readOnly = true)
    public List<String> dueForUpdate(Instant cutoff) {
        return records.findByStatusInAndLastUpdatedBefore(TrackingStatus.ACTIVE, cutoff).stream()
                .map(TrackingRecord::getTrackingNumber)
                .toList();
    }

    public List<CityInfo> knownCities() {
        return cities.all().entrySet().stream()
                .map(e -> new CityInfo(e.getKey(), e.getValue().lat(), e.getValue().lng()))
                .toList();
    }

    private TrackingRecord find(String trackingNumber) {
        return records.findByTrackingNumber(trackingNumber)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No shipment found with tracking number " + trackingNumber));
    }

    private TrackingSummary summary(TrackingRecord r) {
        return new TrackingSummary(r.getTrackingNumber(), r.getStatus().name(), r.getCurrentLocation(),
                engine.progress(state(r)), str(r.getEstimatedDelivery()), str(r.getLastUpdated()));
    }

    private static ProgressState state(TrackingRecord r) {
        return new ProgressState(r.getStatus(), r.getCurrentStep(), r.getTotalSteps());
    }

    private static GeoPoint origin(TrackingRecord r) {
        return new GeoPoint(r.getOriginLat(), r.getOriginLng());
    }

    private static GeoPoint destination(TrackingRecord r) {
        return new GeoPoint(r.getDestLat(), r.getDestLng());
    }

    private String describe(TrackingRecord r, ProgressState s, GeoPoint position) {
        return switch (s.status()) {
            case PICKED_UP -> r.getOrigin() + " sorting hub";
            case IN_TRANSIT -> "near " + cities.nearestCity(position);
            case OUT_FOR_DELIVERY -> r.getDestination() + " delivery centre";
            case DELIVERED -> r.getDestination();
            default -> r.getOrigin();
        };
    }

    private static String eventText(TrackingRecord r, ProgressState s) {
        return switch (s.status()) {
            case BOOKED -> "Shipment booked";
            case PICKED_UP -> "Picked up by courier and received at origin hub";
            case IN_TRANSIT -> "Checkpoint " + s.step() + " of " + s.totalSteps() + " reached en route to "
                    + r.getDestination();
            case OUT_FOR_DELIVERY -> "Arrived at destination hub, out for delivery";
            case DELIVERED -> "Delivered" + (r.getReceiverName() != null ? " to " + r.getReceiverName() : "");
            case CANCELLED -> "Shipment cancelled";
        };
    }

    private static String str(Instant instant) {
        return instant == null ? null : instant.toString();
    }
}
