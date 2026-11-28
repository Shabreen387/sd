package com.swiftdispatch.shipment.config;

import com.swiftdispatch.shipment.service.PricingCalculator;
import com.swiftdispatch.shipment.service.TrackingNumberGenerator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ShipmentConfig {

    @Bean
    public PricingCalculator pricingCalculator() {
        return new PricingCalculator();
    }

    @Bean
    public TrackingNumberGenerator trackingNumberGenerator() {
        return new TrackingNumberGenerator();
    }
}
