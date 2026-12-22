package at.htl.sidequest.external;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;

/**
 * Orte ueber die Overpass-API (OpenStreetMap). Alle konfigurierten Server werden parallel gefragt,
 * die erste gueltige Antwort gewinnt.
 */
@Component
public class OverpassPlacesProvider {

    private static final Logger log = LoggerFactory.getLogger(OverpassPlacesProvider.class);
    private static final int MAX_RESULTS = 400;
    private static final int TIMEOUT_SECONDS = 10;

    private final List<String> urls;
    private final RestClient client;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    public OverpassPlacesProvider(@Value("${sidequest.overpass.urls}") List<String> urls,
                                  @Value("${sidequest.user-agent}") String userAgent) {
        this.urls = urls;
        this.client = Http.client(userAgent, Duration.ofSeconds(TIMEOUT_SECONDS + 2));
    }

    public List<OsmPlace> find(double lat, double lon, int radiusMeters, List<PlaceType> types) {
        String body = "data=" + URLEncoder.encode(buildQuery(lat, lon, radiusMeters, types), StandardCharsets.UTF_8);
        CompletionService<List<OsmPlace>> completion = new ExecutorCompletionService<>(executor);
        List<Future<List<OsmPlace>>> futures = new ArrayList<>();
        for (String url : urls) {
            futures.add(completion.submit(() -> request(url, body, types)));
        }
        try {
            for (int i = 0; i < futures.size(); i++) {
                Future<List<OsmPlace>> done = completion.poll(TIMEOUT_SECONDS + 3, TimeUnit.SECONDS);
                if (done == null) {
                    break;
                }
                try {
                    return done.get();
                } catch (ExecutionException e) {
                    log.debug("Overpass-Server fehlgeschlagen: {}", e.getCause().getMessage());
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            futures.forEach(f -> f.cancel(true));
        }
        throw new ExternalServiceException("Overpass-API nicht erreichbar");
    }

    private List<OsmPlace> request(String url, String body, List<PlaceType> types) {
        String response = client.post().uri(url)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(body)
                .retrieve()
                .body(String.class);
        JsonNode root = Http.JSON.readTree(response);
        String remark = root.path("remark").asString("");
        if (remark.contains("error")) {
            // z. B. "runtime error: Query timed out" - Ergebnis waere unvollstaendig
            throw new ExternalServiceException(url + ": " + remark);
        }
        return parse(root, types);
    }

    static String buildQuery(double lat, double lon, int radiusMeters, List<PlaceType> types) {
        String around = String.format(Locale.ROOT, "(around:%d,%.6f,%.6f)", radiusMeters, lat, lon);
        StringBuilder q = new StringBuilder("[out:json][timeout:" + TIMEOUT_SECONDS + "];\n(\n");
        for (PlaceType type : types) {
            q.append("  nwr[\"").append(type.key()).append("\"=\"").append(type.value()).append("\"][\"name\"]")
                    .append(around).append(";\n");
        }
        q.append(");\nout center tags ").append(MAX_RESULTS).append(";");
        return q.toString();
    }

    private static List<OsmPlace> parse(JsonNode root, List<PlaceType> types) {
        List<OsmPlace> places = new ArrayList<>();
        for (JsonNode element : root.path("elements")) {
            Map<String, String> tags = new HashMap<>();
            for (Map.Entry<String, JsonNode> entry : element.path("tags").properties()) {
                tags.put(entry.getKey(), entry.getValue().asString());
            }
            String name = tags.get("name");
            PlaceType type = PlaceType.match(tags, types);
            JsonNode position = element.has("lat") ? element : element.path("center");
            if (name == null || name.isBlank() || type == null || !position.has("lat")) {
                continue;
            }
            String id = element.path("type").asString().charAt(0) + element.path("id").asString();
            places.add(new OsmPlace(id, name, type, position.path("lat").asDouble(), position.path("lon").asDouble(),
                    tags.get("opening_hours")));
        }
        return places;
    }
}
