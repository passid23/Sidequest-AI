package at.htl.sidequest.external;

/** Ort aus OpenStreetMap ohne Entfernung (die haengt vom genauen Standort ab). */
public record OsmPlace(String id, String name, PlaceType type, double lat, double lon, String openingHours) {

    public Place toPlace(double fromLat, double fromLon) {
        return new Place(id, name, type.category(), type.label(), type.indoor(), lat, lon,
                Http.distanceMeters(fromLat, fromLon, lat, lon), openingHours);
    }
}
