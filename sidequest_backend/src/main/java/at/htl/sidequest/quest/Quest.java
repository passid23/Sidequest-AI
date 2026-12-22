package at.htl.sidequest.quest;

import at.htl.sidequest.domain.*;
import at.htl.sidequest.external.Place;
import at.htl.sidequest.user.User;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "quest", indexes = {
        @Index(name = "idx_quest_user_status", columnList = "user_id,status")
})
public class Quest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Verhindert z. B. doppelte XP bei einem Doppelklick auf "Bewerten und abschliessen". */
    @Version
    private long version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private QuestSearch search;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private QuestStatus status = QuestStatus.VORGESCHLAGEN;

    @Column(nullable = false, length = 40)
    private String title;

    @Column(nullable = false, length = 200)
    private String description;

    // Ort wird mitgespeichert, damit er in der Historie auch dann angezeigt wird, wenn es ihn nicht mehr gibt
    @Column(nullable = false)
    private String placeId;
    @Column(nullable = false)
    private String placeName;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Interest placeCategory;
    private String placeTypeLabel;
    private double placeLat;
    private double placeLon;
    private int distanceMeters;

    private int durationMinutes;
    private double costPerPerson;
    private int difficulty;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Setting setting;

    private int xp;
    private int groupSize;

    private boolean weatherAvailable;
    private String weatherText;
    private boolean rainWarning;

    @ElementCollection
    @CollectionTable(name = "quest_step", joinColumns = @JoinColumn(name = "quest_id"))
    @OrderColumn(name = "step_index")
    private List<QuestStep> steps = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    private RejectReason rejectReason;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();
    private Instant startedAt;
    private Instant endedAt;

    private Integer stars;

    @ElementCollection
    @CollectionTable(name = "quest_rating_tag", joinColumns = @JoinColumn(name = "quest_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "tag", nullable = false)
    private Set<RatingTag> ratingTags = new HashSet<>();

    @Column(length = 300)
    private String comment;

    /** Nach 24 Stunden automatisch abgebrochen; der Hinweis wird einmalig angezeigt. */
    private boolean autoEnded;
    private boolean autoEndNoticeShown;

    protected Quest() {
    }

    public Quest(User user, QuestSearch search, String title, String description, Place place, List<String> steps,
                 int durationMinutes, double costPerPerson, int difficulty, Setting setting, int xp, int groupSize) {
        this.user = user;
        this.search = search;
        this.title = title;
        this.description = description;
        this.placeId = place.id();
        this.placeName = place.name();
        this.placeCategory = place.category();
        this.placeTypeLabel = place.typeLabel();
        this.placeLat = place.lat();
        this.placeLon = place.lon();
        this.distanceMeters = place.distanceMeters();
        steps.forEach(text -> this.steps.add(new QuestStep(text)));
        this.durationMinutes = durationMinutes;
        this.costPerPerson = costPerPerson;
        this.difficulty = difficulty;
        this.setting = setting;
        this.xp = xp;
        this.groupSize = groupSize;
    }

    public void setWeather(boolean available, String text, boolean rainWarning) {
        this.weatherAvailable = available;
        this.weatherText = text;
        this.rainWarning = rainWarning;
    }

    public void reject(RejectReason reason) {
        status = QuestStatus.ABGELEHNT;
        rejectReason = reason;
    }

    public void start(Instant now) {
        status = QuestStatus.AKTIV;
        startedAt = now;
    }

    public void cancel(Instant now, boolean automatically) {
        status = QuestStatus.ABGEBROCHEN;
        endedAt = now;
        autoEnded = automatically;
    }

    public void complete(Instant now, int stars, Set<RatingTag> tags, String comment) {
        status = QuestStatus.ABGESCHLOSSEN;
        endedAt = now;
        this.stars = stars;
        this.ratingTags = new HashSet<>(tags);
        this.comment = comment;
    }

    public boolean allStepsDone() {
        return steps.stream().allMatch(QuestStep::isDone);
    }

    public void markAutoEndNoticeShown() {
        autoEndNoticeShown = true;
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public QuestSearch getSearch() { return search; }
    public QuestStatus getStatus() { return status; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getPlaceId() { return placeId; }
    public String getPlaceName() { return placeName; }
    public Interest getPlaceCategory() { return placeCategory; }
    public String getPlaceTypeLabel() { return placeTypeLabel; }
    public double getPlaceLat() { return placeLat; }
    public double getPlaceLon() { return placeLon; }
    public int getDistanceMeters() { return distanceMeters; }
    public int getDurationMinutes() { return durationMinutes; }
    public double getCostPerPerson() { return costPerPerson; }
    public int getDifficulty() { return difficulty; }
    public Setting getSetting() { return setting; }
    public int getXp() { return xp; }
    public int getGroupSize() { return groupSize; }
    public boolean isWeatherAvailable() { return weatherAvailable; }
    public String getWeatherText() { return weatherText; }
    public boolean isRainWarning() { return rainWarning; }
    public List<QuestStep> getSteps() { return steps; }
    public RejectReason getRejectReason() { return rejectReason; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getEndedAt() { return endedAt; }
    public Integer getStars() { return stars; }
    public Set<RatingTag> getRatingTags() { return ratingTags; }
    public String getComment() { return comment; }
    public boolean isAutoEnded() { return autoEnded; }
}
