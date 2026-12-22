package at.htl.sidequest.user;

import at.htl.sidequest.domain.Interest;
import at.htl.sidequest.domain.Mobility;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "app_user")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String displayName;

    /** Immer in Kleinbuchstaben gespeichert. */
    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    private boolean onboardingDone;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_interest", joinColumns = @JoinColumn(name = "user_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "interest", nullable = false)
    private Set<Interest> interests = new HashSet<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_mobility", joinColumns = @JoinColumn(name = "user_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "mobility", nullable = false)
    private Set<Mobility> mobility = new HashSet<>();

    private int defaultBudget = 10;

    private long totalXp;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    protected User() {
    }

    public User(String displayName, String email, String passwordHash) {
        this.displayName = displayName;
        this.email = email;
        this.passwordHash = passwordHash;
        applyDefaultPreferences();
    }

    /** Standardwerte beim Ueberspringen des Onboardings: alle Interessen, zu Fuss und Oeffis, 10 Euro. */
    public void applyDefaultPreferences() {
        interests = new HashSet<>(EnumSet.allOf(Interest.class));
        mobility = new HashSet<>(Set.of(Mobility.ZU_FUSS, Mobility.OEFFIS));
        defaultBudget = 10;
    }

    /** Suchradius aus dem schnellsten Verkehrsmittel. */
    public int maxRadiusMeters() {
        return mobility.stream().mapToInt(Mobility::getRadiusMeters).max()
                .orElse(Mobility.ZU_FUSS.getRadiusMeters());
    }

    public void addXp(int xp) {
        totalXp += xp;
    }

    public Long getId() { return id; }
    public String getDisplayName() { return displayName; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public boolean isOnboardingDone() { return onboardingDone; }
    public void setOnboardingDone(boolean onboardingDone) { this.onboardingDone = onboardingDone; }
    public Set<Interest> getInterests() { return interests; }
    public void setInterests(Set<Interest> interests) { this.interests = new HashSet<>(interests); }
    public Set<Mobility> getMobility() { return mobility; }
    public void setMobility(Set<Mobility> mobility) { this.mobility = new HashSet<>(mobility); }
    public int getDefaultBudget() { return defaultBudget; }
    public void setDefaultBudget(int defaultBudget) { this.defaultBudget = defaultBudget; }
    public long getTotalXp() { return totalXp; }
    public Instant getCreatedAt() { return createdAt; }
}
