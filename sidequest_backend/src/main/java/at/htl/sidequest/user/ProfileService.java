package at.htl.sidequest.user;

import at.htl.sidequest.common.ApiException;
import at.htl.sidequest.domain.Interest;
import at.htl.sidequest.domain.QuestStatus;
import at.htl.sidequest.quest.Levels;
import at.htl.sidequest.quest.Quest;
import at.htl.sidequest.quest.QuestRepository;
import at.htl.sidequest.user.UserDtos.MeDto;
import at.htl.sidequest.user.UserDtos.PreferencesDto;
import at.htl.sidequest.user.UserDtos.ProfileDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ProfileService {

    private final UserRepository userRepository;
    private final QuestRepository questRepository;
    private final ZoneId zone;

    public ProfileService(UserRepository userRepository, QuestRepository questRepository,
                          @Value("${sidequest.timezone}") String timezone) {
        this.userRepository = userRepository;
        this.questRepository = questRepository;
        this.zone = ZoneId.of(timezone);
    }

    @Transactional(readOnly = true)
    public MeDto me(long userId) {
        return toMe(load(userId));
    }

    @Transactional
    public MeDto updatePreferences(long userId, PreferencesDto preferences) {
        if (preferences.defaultBudget() % 5 != 0) {
            throw ApiException.field("defaultBudget", "Das Budget muss in 5-€-Schritten angegeben werden.");
        }
        User user = load(userId);
        user.setInterests(preferences.interests());
        user.setMobility(preferences.mobility());
        user.setDefaultBudget(preferences.defaultBudget());
        user.setOnboardingDone(true);
        return toMe(user);
    }

    @Transactional(readOnly = true)
    public ProfileDto profile(long userId) {
        User user = load(userId);
        List<Quest> completed = questRepository.findByUserIdAndStatus(userId, QuestStatus.ABGESCHLOSSEN);
        LocalDate thisWeek = weekStart(LocalDate.now(zone));

        Set<LocalDate> weeks = completed.stream()
                .map(q -> weekStart(q.getEndedAt().atZone(zone).toLocalDate()))
                .collect(Collectors.toSet());
        int questsThisWeek = (int) completed.stream()
                .filter(q -> weekStart(q.getEndedAt().atZone(zone).toLocalDate()).equals(thisWeek))
                .count();

        int level = Levels.levelFor(user.getTotalXp());
        return new ProfileDto(user.getDisplayName(), level, user.getTotalXp(), Levels.minXpFor(level),
                Levels.minXpFor(level + 1), completed.size(), questsThisWeek, weekStreak(weeks, thisWeek),
                favoriteCategory(completed));
    }

    /**
     * Kalenderwochen direkt hintereinander mit mindestens einer abgeschlossenen Quest. Die aktuelle Woche
     * zaehlt mit, sobald darin eine Quest abgeschlossen wurde; sonst wird ab der Vorwoche gezaehlt.
     */
    static int weekStreak(Set<LocalDate> weeksWithQuest, LocalDate thisWeek) {
        LocalDate week = weeksWithQuest.contains(thisWeek) ? thisWeek : thisWeek.minusWeeks(1);
        int streak = 0;
        while (weeksWithQuest.contains(week)) {
            streak++;
            week = week.minusWeeks(1);
        }
        return streak;
    }

    /** Kategorie mit den meisten abgeschlossenen Quests, bei Gleichstand die besser bewertete. */
    static String favoriteCategory(List<Quest> completed) {
        Map<Interest, List<Quest>> byCategory = completed.stream()
                .collect(Collectors.groupingBy(Quest::getPlaceCategory));
        return byCategory.entrySet().stream()
                .max(Comparator.<Map.Entry<Interest, List<Quest>>>comparingInt(e -> e.getValue().size())
                        .thenComparingDouble(e -> e.getValue().stream()
                                .filter(q -> q.getStars() != null)
                                .mapToInt(Quest::getStars).average().orElse(0)))
                .map(e -> e.getKey().getLabel())
                .orElse(null);
    }

    private static LocalDate weekStart(LocalDate date) {
        return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    private User load(long userId) {
        return userRepository.findById(userId).orElseThrow(ApiException::notFound);
    }

    private static MeDto toMe(User user) {
        return new MeDto(user.getId(), user.getDisplayName(), user.getEmail(), user.isOnboardingDone(),
                new PreferencesDto(Set.copyOf(user.getInterests()), Set.copyOf(user.getMobility()),
                        user.getDefaultBudget()),
                user.getTotalXp(), Levels.levelFor(user.getTotalXp()));
    }
}
