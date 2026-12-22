package at.htl.sidequest.external;

import org.springframework.stereotype.Component;

/** Nominatim erlaubt hoechstens eine Anfrage pro Sekunde (Nutzungsrichtlinie). */
@Component
public class NominatimRateLimiter {

    private static final long MIN_GAP_MILLIS = 1_100;

    private long lastRequest;

    public synchronized void acquire() {
        long wait = lastRequest + MIN_GAP_MILLIS - System.currentTimeMillis();
        if (wait > 0) {
            try {
                Thread.sleep(wait);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new ExternalServiceException("Abgebrochen");
            }
        }
        lastRequest = System.currentTimeMillis();
    }
}
