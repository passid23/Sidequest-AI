package at.htl.sidequest.external;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.JsonNode;

import java.net.URI;
import java.time.Duration;
import java.util.Optional;

/** Geocoding ueber OpenStreetMap Nominatim. */
@Component
public class NominatimGeocodingProvider implements GeocodingProvider {

    private final String url;
    private final RestClient client;
    private final NominatimRateLimiter rateLimiter;

    public NominatimGeocodingProvider(@Value("${sidequest.nominatim.url}") String url,
                                      @Value("${sidequest.user-agent}") String userAgent,
                                      NominatimRateLimiter rateLimiter) {
        this.url = url;
        this.client = Http.client(userAgent, Duration.ofSeconds(6));
        this.rateLimiter = rateLimiter;
    }

    @Override
    public Optional<GeoResult> search(String query) {
        // Als URI uebergeben, damit RestClient die Parameter nicht ein zweites Mal kodiert
        URI uri = UriComponentsBuilder.fromUriString(url)
                .queryParam("q", query)
                .queryParam("format", "jsonv2")
                .queryParam("limit", 1)
                .queryParam("accept-language", "de")
                .encode()
                .build()
                .toUri();
        try {
            rateLimiter.acquire();
            JsonNode results = Http.JSON.readTree(client.get().uri(uri).retrieve().body(String.class));
            if (!results.isArray() || results.isEmpty()) {
                return Optional.empty();
            }
            JsonNode first = results.get(0);
            String label = first.path("display_name").asString();
            // Nur die ersten Teile anzeigen, z. B. "Hauptplatz, Linz"
            String[] parts = label.split(",\\s*");
            String shortLabel = parts.length > 2 ? parts[0] + ", " + parts[parts.length > 3 ? 2 : 1] : label;
            return Optional.of(new GeoResult(first.path("lat").asDouble(), first.path("lon").asDouble(), shortLabel));
        } catch (RuntimeException e) {
            throw new ExternalServiceException("Geocoding nicht erreichbar", e);
        }
    }
}
