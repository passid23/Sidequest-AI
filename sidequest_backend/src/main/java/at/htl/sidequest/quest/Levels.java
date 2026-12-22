package at.htl.sidequest.quest;

/** XP- und Level-Berechnung laut US-04 und US-08. */
public final class Levels {

    private Levels() {
    }

    /** Gesamt-XP, ab denen ein Level erreicht ist: 250 * n * (n - 1). */
    public static long minXpFor(int level) {
        return 250L * level * (level - 1);
    }

    public static int levelFor(long totalXp) {
        int level = 1;
        while (minXpFor(level + 1) <= totalXp) {
            level++;
        }
        return level;
    }

    /** 150 XP pro Schwierigkeitsstufe, +50 XP ab 2 Personen. */
    public static int xpFor(int difficulty, int groupSize) {
        return difficulty * 150 + (groupSize >= 2 ? 50 : 0);
    }
}
