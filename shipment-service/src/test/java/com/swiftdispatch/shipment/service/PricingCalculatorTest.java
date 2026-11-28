package com.swiftdispatch.shipment.service;

import com.swiftdispatch.shipment.model.ServiceType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PricingCalculatorTest {

    private final PricingCalculator calculator = new PricingCalculator();

    @Test
    void standardPriceIsBasePlusPerKg() {
        // 60 + 18 * 2.0
        assertThat(calculator.price(2.0, ServiceType.STANDARD)).isEqualByComparingTo(new BigDecimal("96.00"));
    }

    @Test
    void weightIsRoundedUpToHalfKilo() {
        // 1.2 kg is billed as 1.5 kg: 60 + 27
        assertThat(calculator.price(1.2, ServiceType.STANDARD)).isEqualByComparingTo(new BigDecimal("87.00"));
    }

    @Test
    void expressCostsFiftyPercentMore() {
        assertThat(calculator.price(2.0, ServiceType.EXPRESS)).isEqualByComparingTo(new BigDecimal("144.00"));
    }

    @Test
    void tinyParcelIsBilledAtMinimumWeight() {
        assertThat(calculator.price(0.1, ServiceType.STANDARD)).isEqualByComparingTo(new BigDecimal("69.00"));
    }

    @Test
    void nonPositiveWeightIsRejected() {
        assertThatThrownBy(() -> calculator.price(0, ServiceType.STANDARD))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
