package com.swiftdispatch.shipment.service;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class TrackingNumberGeneratorTest {

    @Test
    void numbersHaveExpectedFormatAndAreUnique() {
        TrackingNumberGenerator generator = new TrackingNumberGenerator();
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 1_000; i++) {
            String n = generator.next();
            assertThat(n).matches("^SD\\d{6}[A-HJ-NP-Z2-9]{6}$");
            seen.add(n);
        }
        assertThat(seen).hasSize(1_000);
    }
}
