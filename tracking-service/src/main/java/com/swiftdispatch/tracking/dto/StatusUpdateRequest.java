package com.swiftdispatch.tracking.dto;

import com.swiftdispatch.tracking.model.TrackingStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Manual checkpoint update by a dispatcher (ADMIN). */
public record StatusUpdateRequest(@NotNull TrackingStatus status, @Size(max = 120) String location,
                                  @Size(max = 300) String note) {
}
