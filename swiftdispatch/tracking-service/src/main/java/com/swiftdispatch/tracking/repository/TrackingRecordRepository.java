package com.swiftdispatch.tracking.repository;

import com.swiftdispatch.tracking.model.TrackingRecord;
import com.swiftdispatch.tracking.model.TrackingStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TrackingRecordRepository extends JpaRepository<TrackingRecord, Long> {
    Optional<TrackingRecord> findByTrackingNumber(String trackingNumber);

    List<TrackingRecord> findByTrackingNumberIn(Collection<String> trackingNumbers);

    List<TrackingRecord> findByStatusInAndLastUpdatedBefore(Collection<TrackingStatus> statuses, Instant cutoff);
}
