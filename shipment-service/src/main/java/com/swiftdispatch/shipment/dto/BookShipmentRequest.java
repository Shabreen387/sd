package com.swiftdispatch.shipment.dto;

import com.swiftdispatch.shipment.model.ServiceType;
import jakarta.validation.constraints.*;

public record BookShipmentRequest(
        @NotBlank String senderName,
        @NotBlank @Pattern(regexp = "^[+0-9 ()-]{7,20}$", message = "must be a valid phone number") String senderPhone,
        @NotBlank String receiverName,
        @NotBlank @Pattern(regexp = "^[+0-9 ()-]{7,20}$", message = "must be a valid phone number") String receiverPhone,
        @Size(max = 255) String receiverAddress,
        @NotBlank String origin,
        @NotBlank String destination,
        @NotNull @Positive @DecimalMax("500.0") Double weightKg,
        @Size(max = 255) String packageDescription,
        ServiceType serviceType) {
}
