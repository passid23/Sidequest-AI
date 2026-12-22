package at.htl.sidequest.external;

import java.util.Optional;

public interface WeatherProvider {

    /** Aktuelles Wetter oder leer, wenn die Wetter-API nicht erreichbar ist. */
    Optional<WeatherInfo> current(double lat, double lon);
}
