package at.htl.sidequest.external;

import at.htl.sidequest.common.ApiException;
import at.htl.sidequest.external.GeocodingProvider.GeoResult;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.format.DateTimeFormatter;

@RestController
@RequestMapping("/api")
public class LocationController {

    public record WeatherDto(double temperature, String description, boolean raining, String sunset, String text) {
    }

    private final WeatherProvider weatherProvider;
    private final GeocodingProvider geocodingProvider;

    public LocationController(WeatherProvider weatherProvider, GeocodingProvider geocodingProvider) {
        this.weatherProvider = weatherProvider;
        this.geocodingProvider = geocodingProvider;
    }

    @GetMapping("/weather")
    public WeatherDto weather(@RequestParam double lat, @RequestParam double lon) {
        checkCoordinates(lat, lon);
        WeatherInfo w = weatherProvider.current(lat, lon)
                .orElseThrow(() -> new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "WEATHER_UNAVAILABLE",
                        "Wetter gerade nicht verfügbar"));
        return new WeatherDto(w.temperature(), w.description(), w.raining(),
                w.sunset() == null ? null : w.sunset().format(DateTimeFormatter.ofPattern("HH:mm")), w.shortText());
    }

    @GetMapping("/geocode")
    public GeoResult geocode(@RequestParam String q) {
        String query = q.trim();
        if (query.length() < 2 || query.length() > 200) {
            throw ApiException.field("location", "Ort nicht gefunden. Bitte überprüfe die Eingabe.");
        }
        try {
            return geocodingProvider.search(query)
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "LOCATION_NOT_FOUND",
                            "Ort nicht gefunden. Bitte überprüfe die Eingabe."));
        } catch (ExternalServiceException e) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "GEOCODING_UNAVAILABLE",
                    "Die Ortssuche ist gerade nicht erreichbar. Bitte versuche es später erneut.");
        }
    }

    private static void checkCoordinates(double lat, double lon) {
        if (lat < -90 || lat > 90 || lon < -180 || lon > 180) {
            throw ApiException.field("location", "Ungültiger Standort.");
        }
    }
}
