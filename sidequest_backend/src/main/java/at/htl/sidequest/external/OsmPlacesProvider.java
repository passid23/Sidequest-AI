package at.htl.sidequest.external;

import at.htl.sidequest.domain.Interest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.*;

/**
 * Places-API aus OpenStreetMap-Daten (kostenlos, ohne API-Key).
 * Hauptquelle ist Overpass; ist sie nicht erreichbar, wird Nominatim verwendet und Overpass fuer
 * einige Minuten uebersprungen. Ergebnisse werden einige Stunden zwischengespeichert, damit z. B.
 * "Andere Quest" keine neue Abfrage braucht.
 */
@Component
public class OsmPlacesProvider implements PlacesProvider {

    private static final Logger log = LoggerFactory.getLogger(OsmPlacesProvider.class);
    private static final Duration CACHE_TTL = Duration.ofHours(6);
    private static final Duration OVERPASS_PAUSE = Duration.ofMinutes(5);
    private static final int CACHE_SIZE = 200;

    private record CacheEntry(int radiusMeters, List<OsmPlace> places, Instant createdAt) {
    }

    private final OverpassPlacesProvider overpass;
    private final NominatimPlacesProvider nominatim;
    private volatile Instant overpassPausedUntil = Instant.MIN;
    private final Map<String, CacheEntry> cache = Collections.synchronizedMap(
            new LinkedHashMap<>(16, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, CacheEntry> eldest) {
                    return size() > CACHE_SIZE;
                }
            });

    public OsmPlacesProvider(OverpassPlacesProvider overpass, NominatimPlacesProvider nominatim) {
        this.overpass = overpass;
        this.nominatim = nominatim;
    }

    @Override
    public List<Place> findPlaces(double lat, double lon, int radiusMeters, Set<Interest> interests) {
        List<PlaceType> types = PlaceType.forInterests(interests);
        if (types.isEmpty()) {
            return List.of();
        }
        // ca. 100-m-Raster: Suchen am (fast) selben Ort nutzen denselben Cache-Eintrag
        String key = String.format(Locale.ROOT, "%.3f|%.3f|%s", lat, lon, new TreeSet<>(interests));
        CacheEntry cached = cache.get(key);
        List<OsmPlace> raw;
        if (cached != null && cached.radiusMeters() >= radiusMeters
                && cached.createdAt().plus(CACHE_TTL).isAfter(Instant.now())) {
            raw = cached.places();
        } else {
            raw = dedupe(load(lat, lon, radiusMeters, types));
            cache.put(key, new CacheEntry(radiusMeters, raw, Instant.now()));
        }
        return raw.stream()
                .map(p -> p.toPlace(lat, lon))
                .filter(p -> p.distanceMeters() <= radiusMeters)
                .toList();
    }

    private List<OsmPlace> load(double lat, double lon, int radiusMeters, List<PlaceType> types) {
        if (Instant.now().isAfter(overpassPausedUntil)) {
            try {
                return overpass.find(lat, lon, radiusMeters, types);
            } catch (ExternalServiceException e) {
                log.warn("Overpass nicht erreichbar, verwende Nominatim ({} Min. Pause)", OVERPASS_PAUSE.toMinutes());
                overpassPausedUntil = Instant.now().plus(OVERPASS_PAUSE);
            }
        }
        return nominatim.find(lat, lon, radiusMeters, types);
    }

    /** Gleichnamige Orte derselben Art (z. B. mehrere Teile eines Parks) nur einmal verwenden. */
    private static List<OsmPlace> dedupe(List<OsmPlace> places) {
        Set<String> seen = new HashSet<>();
        return places.stream()
                .filter(p -> seen.add(p.name().toLowerCase(Locale.ROOT) + "|" + p.type().value()))
                .toList();
    }
}
