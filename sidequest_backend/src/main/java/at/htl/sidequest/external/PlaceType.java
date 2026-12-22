package at.htl.sidequest.external;

import at.htl.sidequest.domain.Interest;

import java.util.List;
import java.util.Map;

/** Zuordnung von OpenStreetMap-Tags zu den Interessen der App. */
public record PlaceType(String key, String value, Interest category, String label, boolean indoor) {

    public static final List<PlaceType> ALL = List.of(
            // Natur & Outdoor
            new PlaceType("leisure", "park", Interest.NATUR, "Park", false),
            new PlaceType("leisure", "nature_reserve", Interest.NATUR, "Naturschutzgebiet", false),
            new PlaceType("leisure", "garden", Interest.NATUR, "Garten", false),
            new PlaceType("natural", "peak", Interest.NATUR, "Gipfel", false),
            new PlaceType("tourism", "picnic_site", Interest.NATUR, "Picknickplatz", false),
            // Essen & Trinken
            new PlaceType("amenity", "cafe", Interest.ESSEN, "Café", true),
            new PlaceType("amenity", "ice_cream", Interest.ESSEN, "Eisdiele", true),
            new PlaceType("amenity", "restaurant", Interest.ESSEN, "Restaurant", true),
            new PlaceType("shop", "bakery", Interest.ESSEN, "Bäckerei", true),
            new PlaceType("amenity", "marketplace", Interest.ESSEN, "Markt", false),
            // Kultur & Kunst
            new PlaceType("tourism", "museum", Interest.KULTUR, "Museum", true),
            new PlaceType("tourism", "gallery", Interest.KULTUR, "Galerie", true),
            new PlaceType("amenity", "theatre", Interest.KULTUR, "Theater", true),
            new PlaceType("amenity", "library", Interest.KULTUR, "Bibliothek", true),
            new PlaceType("historic", "castle", Interest.KULTUR, "Burg / Schloss", false),
            // Sport & Bewegung
            new PlaceType("leisure", "sports_centre", Interest.SPORT, "Sportzentrum", true),
            new PlaceType("leisure", "water_park", Interest.SPORT, "Bad", true),
            new PlaceType("leisure", "fitness_station", Interest.SPORT, "Outdoor-Fitness", false),
            new PlaceType("leisure", "pitch", Interest.SPORT, "Sportplatz", false),
            new PlaceType("sport", "climbing", Interest.SPORT, "Kletteranlage", true),
            new PlaceType("leisure", "bowling_alley", Interest.SPORT, "Bowling", true),
            // Kreativ
            new PlaceType("amenity", "arts_centre", Interest.KREATIV, "Kulturzentrum", true),
            new PlaceType("shop", "art", Interest.KREATIV, "Kunstladen", true),
            new PlaceType("shop", "craft", Interest.KREATIV, "Bastelladen", true),
            new PlaceType("leisure", "hackerspace", Interest.KREATIV, "Makerspace", true),
            new PlaceType("shop", "second_hand", Interest.KREATIV, "Second-Hand-Laden", true),
            // Fotografie
            new PlaceType("tourism", "viewpoint", Interest.FOTOGRAFIE, "Aussichtspunkt", false),
            new PlaceType("tourism", "artwork", Interest.FOTOGRAFIE, "Kunstwerk", false),
            new PlaceType("historic", "monument", Interest.FOTOGRAFIE, "Denkmal", false),
            // Soziales
            new PlaceType("amenity", "cinema", Interest.SOZIALES, "Kino", true),
            new PlaceType("amenity", "community_centre", Interest.SOZIALES, "Gemeinschaftszentrum", true),
            new PlaceType("leisure", "escape_game", Interest.SOZIALES, "Escape Room", true),
            new PlaceType("leisure", "miniature_golf", Interest.SOZIALES, "Minigolf", false),
            new PlaceType("leisure", "amusement_arcade", Interest.SOZIALES, "Spielhalle", true),
            // Stadt entdecken
            new PlaceType("tourism", "attraction", Interest.STADT, "Sehenswürdigkeit", false),
            new PlaceType("amenity", "fountain", Interest.STADT, "Brunnen", false),
            new PlaceType("place", "square", Interest.STADT, "Platz", false),
            new PlaceType("historic", "building", Interest.STADT, "Historisches Gebäude", false)
    );

    public static List<PlaceType> forInterests(java.util.Set<Interest> interests) {
        return ALL.stream().filter(t -> interests.contains(t.category())).toList();
    }

    /** Erster passender Typ fuer die Tags eines Elements (nur unter den gesuchten Typen). */
    public static PlaceType match(Map<String, String> tags, List<PlaceType> candidates) {
        for (PlaceType type : candidates) {
            if (type.value().equals(tags.get(type.key()))) {
                return type;
            }
        }
        return null;
    }
}
