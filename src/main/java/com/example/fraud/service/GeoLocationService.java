package com.example.fraud.service;

import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Provides lightweight, zero-latency geographic coordinate lookup and Haversine distance
 * calculation for evaluating location mismatches and impossible-travel velocity rules.
 */
@Service
public class GeoLocationService {

    private record GeoPoint(String canonicalCountry, double lat, double lon) {}

    private static final double EARTH_RADIUS_KM = 6371.0;

    private static final Map<String, GeoPoint> KNOWN_LOCATIONS = Map.ofEntries(
            Map.entry("usa", new GeoPoint("usa", 39.8283, -98.5795)),
            Map.entry("us", new GeoPoint("usa", 39.8283, -98.5795)),
            Map.entry("united states", new GeoPoint("usa", 39.8283, -98.5795)),
            Map.entry("new york", new GeoPoint("usa", 40.7128, -74.0060)),
            Map.entry("san francisco", new GeoPoint("usa", 37.7749, -122.4194)),
            Map.entry("chicago", new GeoPoint("usa", 41.8781, -87.6298)),
            Map.entry("canada", new GeoPoint("canada", 56.1304, -106.3468)),
            Map.entry("toronto", new GeoPoint("canada", 43.6532, -79.3832)),
            Map.entry("vancouver", new GeoPoint("canada", 49.2827, -123.1207)),
            Map.entry("uk", new GeoPoint("uk", 55.3781, -3.4360)),
            Map.entry("united kingdom", new GeoPoint("uk", 55.3781, -3.4360)),
            Map.entry("london", new GeoPoint("uk", 51.5074, -0.1278)),
            Map.entry("france", new GeoPoint("france", 46.2276, 2.2137)),
            Map.entry("paris", new GeoPoint("france", 48.8566, 2.3522)),
            Map.entry("germany", new GeoPoint("germany", 51.1657, 10.4515)),
            Map.entry("berlin", new GeoPoint("germany", 52.5200, 13.4050)),
            Map.entry("india", new GeoPoint("india", 20.5937, 78.9629)),
            Map.entry("mumbai", new GeoPoint("india", 19.0760, 72.8777)),
            Map.entry("bengaluru", new GeoPoint("india", 12.9716, 77.5946)),
            Map.entry("delhi", new GeoPoint("india", 28.7041, 77.1025)),
            Map.entry("japan", new GeoPoint("japan", 36.2048, 138.2529)),
            Map.entry("tokyo", new GeoPoint("japan", 35.6762, 139.6503)),
            Map.entry("singapore", new GeoPoint("singapore", 1.3521, 103.8198)),
            Map.entry("australia", new GeoPoint("australia", -25.2744, 133.7751)),
            Map.entry("sydney", new GeoPoint("australia", -33.8688, 151.2093)),
            Map.entry("brazil", new GeoPoint("brazil", -14.2350, -51.9253)),
            Map.entry("uae", new GeoPoint("uae", 23.4241, 53.8478)),
            Map.entry("dubai", new GeoPoint("uae", 25.2048, 55.2708)),
            Map.entry("russia", new GeoPoint("russia", 61.5240, 105.3188)),
            Map.entry("moscow", new GeoPoint("russia", 55.7558, 37.6173)),
            Map.entry("nigeria", new GeoPoint("nigeria", 9.0820, 8.6753)),
            Map.entry("china", new GeoPoint("china", 35.8617, 104.1954)),
            Map.entry("mexico", new GeoPoint("mexico", 23.6345, -102.5528)),
            Map.entry("spain", new GeoPoint("spain", 40.4637, -3.7492)),
            Map.entry("north korea", new GeoPoint("north korea", 40.3399, 127.5101)),
            Map.entry("iran", new GeoPoint("iran", 32.4279, 53.6880)),
            Map.entry("syria", new GeoPoint("syria", 34.8021, 38.9968)),
            Map.entry("somalia", new GeoPoint("somalia", 5.1521, 46.1996)),
            Map.entry("yemen", new GeoPoint("yemen", 15.5527, 48.5164))
    );

    public String normalizeCountry(String rawLocation) {
        if (rawLocation == null || rawLocation.isBlank()) {
            return "";
        }
        String cleaned = rawLocation.trim().toLowerCase(Locale.ROOT);
        if (KNOWN_LOCATIONS.containsKey(cleaned)) {
            return KNOWN_LOCATIONS.get(cleaned).canonicalCountry();
        }
        // Check comma-separated "City, Country" patterns
        if (cleaned.contains(",")) {
            String[] parts = cleaned.split(",");
            for (int i = parts.length - 1; i >= 0; i--) {
                String token = parts[i].trim();
                if (KNOWN_LOCATIONS.containsKey(token)) {
                    return KNOWN_LOCATIONS.get(token).canonicalCountry();
                }
            }
            return parts[parts.length - 1].trim();
        }
        return cleaned;
    }

    public Optional<double[]> resolveCoordinates(String rawLocation) {
        if (rawLocation == null || rawLocation.isBlank()) {
            return Optional.empty();
        }
        String cleaned = rawLocation.trim().toLowerCase(Locale.ROOT);
        if (KNOWN_LOCATIONS.containsKey(cleaned)) {
            GeoPoint gp = KNOWN_LOCATIONS.get(cleaned);
            return Optional.of(new double[]{gp.lat(), gp.lon()});
        }
        if (cleaned.contains(",")) {
            String[] parts = cleaned.split(",");
            for (String part : parts) {
                String token = part.trim();
                if (KNOWN_LOCATIONS.containsKey(token)) {
                    GeoPoint gp = KNOWN_LOCATIONS.get(token);
                    return Optional.of(new double[]{gp.lat(), gp.lon()});
                }
            }
        }
        return Optional.empty();
    }

    public double distanceKm(String locA, String locB) {
        if (locA == null || locB == null) {
            return 0.0;
        }
        String normA = normalizeCountry(locA);
        String normB = normalizeCountry(locB);
        if (normA.equals(normB) && locA.trim().equalsIgnoreCase(locB.trim())) {
            return 0.0;
        }

        Optional<double[]> coordA = resolveCoordinates(locA);
        Optional<double[]> coordB = resolveCoordinates(locB);
        if (coordA.isEmpty() || coordB.isEmpty()) {
            // Distinct unknown countries: conservative international fallback distance
            return normA.equals(normB) ? 0.0 : 3500.0;
        }

        double lat1 = Math.toRadians(coordA.get()[0]);
        double lon1 = Math.toRadians(coordA.get()[1]);
        double lat2 = Math.toRadians(coordB.get()[0]);
        double lon2 = Math.toRadians(coordB.get()[1]);

        double dLat = lat2 - lat1;
        double dLon = lon2 - lon1;

        double a = Math.pow(Math.sin(dLat / 2), 2)
                + Math.cos(lat1) * Math.cos(lat2) * Math.pow(Math.sin(dLon / 2), 2);
        double c = 2 * Math.asin(Math.min(1.0, Math.sqrt(a)));
        return EARTH_RADIUS_KM * c;
    }
}
