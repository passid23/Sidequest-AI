package at.htl.sidequest.external;

import java.util.Optional;

public interface GeocodingProvider {

    record GeoResult(double lat, double lon, String label) {
    }

    /** Wandelt Ort, Strasse oder PLZ in Koordinaten um. Leer, wenn nichts gefunden wurde. */
    Optional<GeoResult> search(String query);
}
