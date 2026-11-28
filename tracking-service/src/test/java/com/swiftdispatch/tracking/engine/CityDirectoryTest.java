package com.swiftdispatch.tracking.engine;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class CityDirectoryTest {

    private final CityDirectory directory = new CityDirectory();

    @Test
    void knownCitiesAreCaseInsensitive() {
        assertThat(directory.isKnown(" mumbai ")).isTrue();
        assertThat(directory.displayName("BENGALURU")).isEqualTo("Bengaluru");
    }

    @Test
    void distanceMumbaiDelhiIsRealistic() {
        double km = directory.resolve("Mumbai").distanceKm(directory.resolve("Delhi"));
        assertThat(km).isCloseTo(1150, within(30.0));
    }

    @Test
    void unknownPlacesGetStableCoordinates() {
        GeoPoint a = directory.resolve("Some Village");
        assertThat(directory.resolve("some village")).isEqualTo(a);
        assertThat(a.lat()).isBetween(10.0, 30.0);
        assertThat(a.lng()).isBetween(72.0, 88.0);
    }

    @Test
    void nearestCityFindsClosestHub() {
        assertThat(directory.nearestCity(new GeoPoint(18.6, 73.9))).isEqualTo("Pune");
    }
}
