package at.htl.sidequest.external;

import java.time.LocalTime;

/**
 * Aktuelles Wetter am Standort.
 *
 * @param sunset Uhrzeit des Sonnenuntergangs (lokale Zeit) oder {@code null}
 */
public record WeatherInfo(double temperature, String description, boolean raining, LocalTime sunset) {

    /** z. B. "14 °C, bewölkt" */
    public String shortText() {
        return Math.round(temperature) + " °C, " + description;
    }
}
