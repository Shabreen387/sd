package com.swiftdispatch.shipment.dto;

import java.math.BigDecimal;

public record QuoteResponse(double weightKg, String serviceType, BigDecimal price, String currency) {
}
