package at.htl.sidequest.domain;

public enum Mood {
    ENTSPANNT("Entspannt"),
    ABENTEUERLUSTIG("Abenteuerlustig"),
    GESELLIG("Gesellig"),
    KREATIV("Kreativ"),
    AKTIV("Aktiv");

    private final String label;

    Mood(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
