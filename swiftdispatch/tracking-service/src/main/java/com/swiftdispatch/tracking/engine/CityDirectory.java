package com.swiftdispatch.tracking.engine;

import java.util.*;

/**
 * Known hub cities with coordinates. Unknown place names get a stable pseudo-location so
 * that any address can still be simulated end to end.
 */
public class CityDirectory {

    private final Map<String, GeoPoint> cities = new LinkedHashMap<>();
    private final Map<String, String> displayNames = new HashMap<>();

    public CityDirectory() {
        add("Agra", 27.1767, 78.0081);
        add("Ahmedabad", 23.0225, 72.5714);
        add("Bengaluru", 12.9716, 77.5946);
        add("Bhopal", 23.2599, 77.4126);
        add("Bhubaneswar", 20.2961, 85.8245);
        add("Chandigarh", 30.7333, 76.7794);
        add("Chennai", 13.0827, 80.2707);
        add("Coimbatore", 11.0168, 76.9558);
        add("Dehradun", 30.3165, 78.0322);
        add("Delhi", 28.7041, 77.1025);
        add("Goa", 15.4909, 73.8278);
        add("Guwahati", 26.1445, 91.7362);
        add("Hyderabad", 17.3850, 78.4867);
        add("Indore", 22.7196, 75.8577);
        add("Jaipur", 26.9124, 75.7873);
        add("Kanpur", 26.4499, 80.3319);
        add("Kochi", 9.9312, 76.2673);
        add("Kolkata", 22.5726, 88.3639);
        add("Lucknow", 26.8467, 80.9462);
        add("Mumbai", 19.0760, 72.8777);
        add("Mysuru", 12.2958, 76.6394);
        add("Nagpur", 21.1458, 79.0882);
        add("Patna", 25.5941, 85.1376);
        add("Pune", 18.5204, 73.8567);
        add("Raipur", 21.2514, 81.6296);
        add("Ranchi", 23.3441, 85.3096);
        add("Surat", 21.1702, 72.8311);
        add("Vadodara", 22.3072, 73.1812);
        add("Varanasi", 25.3176, 82.9739);
        add("Visakhapatnam", 17.6868, 83.2185);
    }

    private void add(String name, double lat, double lng) {
        cities.put(key(name), new GeoPoint(lat, lng));
        displayNames.put(key(name), name);
    }

    private static String key(String name) {
        return name.trim().toLowerCase(Locale.ROOT);
    }

    public boolean isKnown(String name) {
        return name != null && cities.containsKey(key(name));
    }

    /** Coordinates for a city; unknown names map deterministically into a box over India. */
    public GeoPoint resolve(String name) {
        GeoPoint known = cities.get(key(name));
        if (known != null) {
            return known;
        }
        int h = key(name).hashCode();
        double lat = 10 + Math.floorMod(h, 2000) / 100.0;          // 10.00 .. 29.99
        double lng = 72 + Math.floorMod(h / 2000, 1600) / 100.0;   // 72.00 .. 87.99
        return new GeoPoint(lat, lng);
    }

    public String displayName(String name) {
        return displayNames.getOrDefault(key(name), name.trim());
    }

    public String nearestCity(GeoPoint point) {
        String best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Map.Entry<String, GeoPoint> e : cities.entrySet()) {
            double d = point.distanceKm(e.getValue());
            if (d < bestDistance) {
                bestDistance = d;
                best = displayNames.get(e.getKey());
            }
        }
        return best;
    }

    public List<String> names() {
        return List.copyOf(displayNames.values().stream().sorted().toList());
    }

    /** All hub cities with coordinates, alphabetically. */
    public Map<String, GeoPoint> all() {
        Map<String, GeoPoint> result = new TreeMap<>();
        cities.forEach((key, point) -> result.put(displayNames.get(key), point));
        return result;
    }
}
