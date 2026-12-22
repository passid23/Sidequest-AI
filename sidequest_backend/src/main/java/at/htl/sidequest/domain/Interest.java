package at.htl.sidequest.domain;

public enum Interest {
    NATUR("Natur & Outdoor"),
    ESSEN("Essen & Trinken"),
    KULTUR("Kultur & Kunst"),
    SPORT("Sport & Bewegung"),
    KREATIV("Kreativ"),
    FOTOGRAFIE("Fotografie"),
    SOZIALES("Soziales"),
    STADT("Stadt entdecken");

    private final String label;

    Interest(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
