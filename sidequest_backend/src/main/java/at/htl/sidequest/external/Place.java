package at.htl.sidequest.external;

import at.htl.sidequest.domain.Interest;

/**
 * Ein echter Ort aus der Places-API (OpenStreetMap).
 *
 * @param openingHours OSM-Oeffnungszeiten oder {@code null}, wenn unbekannt
 */
public record Place(String id, String name, Interest category, String typeLabel, boolean indoor,
                    double lat, double lon, int distanceMeters, String openingHours) {
}
