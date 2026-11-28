package com.swiftdispatch.tracking.engine;

public record GeoPoint(double lat, double lng) {

    private static final double EARTH_RADIUS_KM = 6371.0;

    public double distanceKm(GeoPoint other) {
        double dLat = Math.toRadians(other.lat - lat);
        double dLng = Math.toRadians(other.lng - lng);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat)) * Math.cos(Math.toRadians(other.lat))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return 2 * EARTH_RADIUS_KM * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    /** Linear interpolation; fraction 0 = this point, 1 = other point. */
    public GeoPoint towards(GeoPoint other, double fraction) {
        double f = Math.max(0, Math.min(1, fraction));
        return new GeoPoint(lat + (other.lat - lat) * f, lng + (other.lng - lng) * f);
    }
}
