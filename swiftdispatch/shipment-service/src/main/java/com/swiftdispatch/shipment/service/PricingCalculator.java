package com.swiftdispatch.shipment.service;

import com.swiftdispatch.shipment.model.ServiceType;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Weight-based tariff: base fee plus per-kg rate, with a multiplier for express service. */
public class PricingCalculator {

    static final BigDecimal BASE_FEE = new BigDecimal("60.00");
    static final BigDecimal PER_KG = new BigDecimal("18.00");
    static final BigDecimal EXPRESS_MULTIPLIER = new BigDecimal("1.50");
    static final double MIN_BILLABLE_KG = 0.5;

    public BigDecimal price(double weightKg, ServiceType serviceType) {
        if (weightKg <= 0) {
            throw new IllegalArgumentException("Weight must be positive");
        }
        double billable = Math.max(MIN_BILLABLE_KG, Math.ceil(weightKg * 2) / 2.0); // round up to 0.5 kg
        BigDecimal price = BASE_FEE.add(PER_KG.multiply(BigDecimal.valueOf(billable)));
        if (serviceType == ServiceType.EXPRESS) {
            price = price.multiply(EXPRESS_MULTIPLIER);
        }
        return price.setScale(2, RoundingMode.HALF_UP);
    }
}
