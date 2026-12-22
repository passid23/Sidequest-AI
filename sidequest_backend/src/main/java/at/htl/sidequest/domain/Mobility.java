package at.htl.sidequest.domain;

public enum Mobility {
    ZU_FUSS(2_000),
    FAHRRAD(5_000),
    OEFFIS(15_000),
    AUTO(15_000);

    /** Suchradius in Metern, wenn das Verkehrsmittel das schnellste der Nutzerin ist. */
    private final int radiusMeters;

    Mobility(int radiusMeters) {
        this.radiusMeters = radiusMeters;
    }

    public int getRadiusMeters() {
        return radiusMeters;
    }
}
