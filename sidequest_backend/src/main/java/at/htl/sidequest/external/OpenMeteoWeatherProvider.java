package at.htl.sidequest.external;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Locale;
import java.util.Optional;

/** Wetter-API Open-Meteo. Kostenlos und ohne API-Key. */
@Component
public class OpenMeteoWeatherProvider implements WeatherProvider {

    private static final Logger log = LoggerFactory.getLogger(OpenMeteoWeatherProvider.class);

    private final String url;
    private final RestClient client;

    public OpenMeteoWeatherProvider(@Value("${sidequest.open-meteo.url}") String url,
                                    @Value("${sidequest.user-agent}") String userAgent) {
        this.url = url;
        this.client = Http.client(userAgent, Duration.ofSeconds(4));
    }

    @Override
    public Optional<WeatherInfo> current(double lat, double lon) {
        String uri = String.format(Locale.ROOT,
                "%s?latitude=%.4f&longitude=%.4f&current=temperature_2m,precipitation,rain,showers,weather_code"
                        + "&daily=sunset&timezone=auto&forecast_days=1", url, lat, lon);
        try {
            JsonNode root = Http.JSON.readTree(client.get().uri(uri).retrieve().body(String.class));
            JsonNode current = root.path("current");
            if (!current.has("temperature_2m")) {
                return Optional.empty();
            }
            int code = current.path("weather_code").asInt();
            boolean raining = current.path("rain").asDouble() > 0 || current.path("showers").asDouble() > 0
                    || isRainCode(code);
            LocalTime sunset = null;
            JsonNode sunsets = root.path("daily").path("sunset");
            if (sunsets.isArray() && !sunsets.isEmpty()) {
                sunset = LocalDateTime.parse(sunsets.get(0).asString()).toLocalTime();
            }
            return Optional.of(new WeatherInfo(current.path("temperature_2m").asDouble(), describe(code), raining, sunset));
        } catch (RuntimeException e) {
            log.warn("Wetter-API nicht erreichbar: {}", e.getMessage());
            return Optional.empty();
        }
    }

    static boolean isRainCode(int code) {
        return (code >= 51 && code <= 67) || (code >= 80 && code <= 82) || code >= 95;
    }

    /** WMO-Wettercodes auf Deutsch. */
    static String describe(int code) {
        if (code == 0) return "klar";
        if (code == 1) return "überwiegend klar";
        if (code == 2) return "teilweise bewölkt";
        if (code == 3) return "bewölkt";
        if (code == 45 || code == 48) return "neblig";
        if (code >= 51 && code <= 57) return "Nieselregen";
        if (code >= 61 && code <= 67) return "Regen";
        if (code >= 71 && code <= 77) return "Schnee";
        if (code >= 80 && code <= 82) return "Regenschauer";
        if (code == 85 || code == 86) return "Schneeschauer";
        if (code >= 95) return "Gewitter";
        return "wechselhaft";
    }
}
