package at.htl.sidequest.external;

import at.htl.sidequest.domain.Interest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.JsonNode;

import java.net.URI;
import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Ersatz-Quelle fuer Orte, wenn Overpass nicht erreichbar ist: Nominatim-Suche nach Ortsarten
 * (z. B. "museum") innerhalb eines Rechtecks um den Standort. Wegen des Limits von einer Anfrage pro
 * Sekunde werden nur einige Ortsarten pro Interesse abgefragt.
 */
@Component
public class NominatimPlacesProvider {

    private static final Logger log = LoggerFactory.getLogger(NominatimPlacesProvider.class);
    private static final int TYPES_PER_INTEREST = 2;
    private static final int MAX_QUERIES = 8;

    private final String url;
    private final RestClient client;
    private final NominatimRateLimiter rateLimiter;
    private final Random random = new Random();

    public NominatimPlacesProvider(@Value("${sidequest.nominatim.url}") String url,
                                   @Value("${sidequest.user-agent}") String userAgent,
                                   NominatimRateLimiter rateLimiter) {
        this.url = url;
        this.client = Http.client(userAgent, Duration.ofSeconds(6));
        this.rateLimiter = rateLimiter;
    }

    public List<OsmPlace> find(double lat, double lon, int radiusMeters, List<PlaceType> types) {
        double dLat = radiusMeters / 111_320.0;
        double dLon = radiusMeters / (111_320.0 * Math.cos(Math.toRadians(lat)));
        String viewbox = String.format(Locale.ROOT, "%.5f,%.5f,%.5f,%.5f", lon - dLon, lat + dLat, lon + dLon, lat - dLat);

        List<OsmPlace> places = new ArrayList<>();
        int failures = 0;
        List<PlaceType> selection = pickTypes(types);
        for (PlaceType type : selection) {
            try {
                places.addAll(search(type, viewbox));
            } catch (RuntimeException e) {
                failures++;
                log.debug("Nominatim-Suche nach {} fehlgeschlagen: {}", type.value(), e.getMessage());
            }
        }
        if (failures == selection.size()) {
            throw new ExternalServiceException("Nominatim nicht erreichbar");
        }
        return places;
    }

    /** Pro Interesse zufaellig einige Ortsarten, damit die Vorschlaege abwechslungsreich bleiben. */
    private List<PlaceType> pickTypes(List<PlaceType> types) {
        Map<Interest, List<PlaceType>> byInterest = types.stream()
                .collect(Collectors.groupingBy(PlaceType::category, LinkedHashMap::new, Collectors.toList()));
        List<PlaceType> picked = new ArrayList<>();
        for (List<PlaceType> list : byInterest.values()) {
            List<PlaceType> shuffled = new ArrayList<>(list);
            Collections.shuffle(shuffled, random);
            picked.addAll(shuffled.subList(0, Math.min(TYPES_PER_INTEREST, shuffled.size())));
        }
        Collections.shuffle(picked, random);
        return picked.subList(0, Math.min(MAX_QUERIES, picked.size()));
    }

    private List<OsmPlace> search(PlaceType type, String viewbox) {
        URI uri = UriComponentsBuilder.fromUriString(url)
                .queryParam("q", type.value().replace('_', ' '))
                .queryParam("format", "jsonv2")
                .queryParam("limit", 40)
                .queryParam("bounded", 1)
                .queryParam("viewbox", viewbox)
                .queryParam("extratags", 1)
                .queryParam("accept-language", "de")
                .encode()
                .build()
                .toUri();
        rateLimiter.acquire();
        JsonNode results = Http.JSON.readTree(client.get().uri(uri).retrieve().body(String.class));
        List<OsmPlace> places = new ArrayList<>();
        for (JsonNode r : results) {
            String name = r.path("name").asString("");
            // Nur Treffer, die wirklich zur gesuchten Ortsart gehoeren
            if (name.isBlank() || !type.key().equals(r.path("category").asString())
                    || !type.value().equals(r.path("type").asString())) {
                continue;
            }
            String osmType = r.path("osm_type").asString("n");
            String openingHours = r.path("extratags").path("opening_hours").asString(null);
            places.add(new OsmPlace(osmType.charAt(0) + r.path("osm_id").asString(), name, type,
                    r.path("lat").asDouble(), r.path("lon").asDouble(), openingHours));
        }
        return places;
    }
}
