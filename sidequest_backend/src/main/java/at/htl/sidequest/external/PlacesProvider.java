package at.htl.sidequest.external;

import at.htl.sidequest.domain.Interest;

import java.util.List;
import java.util.Set;

public interface PlacesProvider {

    /**
     * Sucht benannte Orte im Umkreis, die zu den Interessen passen.
     *
     * @throws ExternalServiceException wenn die Places-API nicht erreichbar ist
     */
    List<Place> findPlaces(double lat, double lon, int radiusMeters, Set<Interest> interests);
}
