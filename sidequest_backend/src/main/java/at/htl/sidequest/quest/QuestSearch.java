package at.htl.sidequest.quest;

import at.htl.sidequest.domain.Mood;
import at.htl.sidequest.domain.RejectReason;
import at.htl.sidequest.domain.Setting;
import at.htl.sidequest.user.User;
import jakarta.persistence.*;

import java.time.Instant;

/**
 * Eine Suche mit den Angaben aus dem Formular "Was machst du heute?".
 * Alle Quests, die ueber "Andere Quest" nachgeladen werden, gehoeren zur selben Suche.
 */
@Entity
@Table(name = "quest_search")
public class QuestSearch {

    public static final int MAX_REJECTIONS = 5;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private User user;

    private double lat;
    private double lon;
    private int timeMinutes;
    private int budgetPerPerson;
    private int groupSize;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Mood mood;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Setting setting;

    /** Durch Ablehnungsgruende angepasste Werte fuer die naechste Quest. */
    private int currentTimeMinutes;
    private double currentBudget;
    private double radiusFactor = 1.0;

    private int rejectedCount;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    protected QuestSearch() {
    }

    public QuestSearch(User user, double lat, double lon, int timeMinutes, int budgetPerPerson, int groupSize,
                       Mood mood, Setting setting) {
        this.user = user;
        this.lat = lat;
        this.lon = lon;
        this.timeMinutes = timeMinutes;
        this.budgetPerPerson = budgetPerPerson;
        this.groupSize = groupSize;
        this.mood = mood;
        this.setting = setting;
        this.currentTimeMinutes = timeMinutes;
        this.currentBudget = budgetPerPerson;
    }

    /** Passt die naechste Anfrage an den Ablehnungsgrund an. */
    public void registerRejection(RejectReason reason) {
        rejectedCount++;
        if (reason == null) {
            return;
        }
        switch (reason) {
            case ZU_TEUER -> currentBudget = currentBudget / 2;
            case ZU_WEIT -> radiusFactor = radiusFactor / 2;
            case ZU_LANG -> currentTimeMinutes = Math.max(15, currentTimeMinutes / 2);
            default -> {
            }
        }
    }

    public boolean isLimitReached() {
        return rejectedCount >= MAX_REJECTIONS;
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public double getLat() { return lat; }
    public double getLon() { return lon; }
    public int getTimeMinutes() { return timeMinutes; }
    public int getBudgetPerPerson() { return budgetPerPerson; }
    public int getGroupSize() { return groupSize; }
    public Mood getMood() { return mood; }
    public Setting getSetting() { return setting; }
    public int getCurrentTimeMinutes() { return currentTimeMinutes; }
    public double getCurrentBudget() { return currentBudget; }
    public double getRadiusFactor() { return radiusFactor; }
    public int getRejectedCount() { return rejectedCount; }
}
