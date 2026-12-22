package at.htl.sidequest.quest;

import at.htl.sidequest.common.ApiException;
import at.htl.sidequest.domain.*;
import at.htl.sidequest.external.*;
import at.htl.sidequest.quest.QuestDtos.*;
import at.htl.sidequest.quest.QuestValidator.LlmQuest;
import at.htl.sidequest.user.User;
import at.htl.sidequest.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class QuestService {

    private static final Logger log = LoggerFactory.getLogger(QuestService.class);

    public static final Set<Integer> TIME_OPTIONS = Set.of(30, 60, 120, 180, 300);
    private static final int MAX_PLACES_FOR_LLM = 12;
    private static final int HISTORY_PAGE_SIZE = 20;
    private static final Duration MIN_QUEST_DURATION = Duration.ofMinutes(10);
    private static final Duration MAX_ACTIVE_DURATION = Duration.ofHours(24);
    private static final String LIMIT_MESSAGE = "Ändere deine Angaben, um neue Ideen zu bekommen.";

    private final QuestRepository questRepository;
    private final QuestSearchRepository searchRepository;
    private final UserRepository userRepository;
    private final PlacesProvider placesProvider;
    private final WeatherProvider weatherProvider;
    private final QuestGenerator questGenerator;
    private final ZoneId zone;
    private final Random random = new Random();

    public QuestService(QuestRepository questRepository, QuestSearchRepository searchRepository,
                        UserRepository userRepository, PlacesProvider placesProvider,
                        WeatherProvider weatherProvider, QuestGenerator questGenerator,
                        @Value("${sidequest.timezone}") String timezone) {
        this.questRepository = questRepository;
        this.searchRepository = searchRepository;
        this.userRepository = userRepository;
        this.placesProvider = placesProvider;
        this.weatherProvider = weatherProvider;
        this.questGenerator = questGenerator;
        this.zone = ZoneId.of(timezone);
    }

    // ---------------------------------------------------------------- US-04 / US-05: Generieren

    /**
     * Bewusst ohne Transaktion: Wetter, Places-API und LLM koennen mehrere Sekunden dauern.
     * Die Repository-Aufrufe sind einzeln transaktional.
     */
    public QuestDto generate(long userId, GenerateRequest request) {
        if (questRepository.existsByUserIdAndStatus(userId, QuestStatus.AKTIV)) {
            throw new ApiException(HttpStatus.CONFLICT, "ACTIVE_QUEST",
                    "Du hast bereits eine aktive Quest. Brich sie zuerst ab, um eine neue zu suchen.");
        }
        User user = userRepository.findById(userId).orElseThrow(ApiException::notFound);

        QuestSearch search;
        if (request.searchId() != null) {
            search = searchRepository.findByIdAndUserId(request.searchId(), userId).orElseThrow(ApiException::notFound);
            if (search.isLimitReached()) {
                throw new ApiException(HttpStatus.CONFLICT, "LIMIT_REACHED", LIMIT_MESSAGE);
            }
        } else {
            validateNewSearch(request);
            search = searchRepository.save(new QuestSearch(user, request.lat(), request.lon(), request.timeMinutes(),
                    request.budgetPerPerson(), request.groupSize(), request.mood(), request.setting()));
        }

        Optional<WeatherInfo> weather = weatherProvider.current(search.getLat(), search.getLon());
        boolean raining = weather.map(WeatherInfo::raining).orElse(false);
        Set<Setting> allowedSettings = allowedSettings(search.getSetting(), raining);

        int radius = (int) Math.round(user.maxRadiusMeters()
                * (search.getCurrentTimeMinutes() <= 30 ? 0.5 : 1.0) * search.getRadiusFactor());
        List<Place> candidates = findCandidates(user, search, radius, allowedSettings);
        if (candidates.isEmpty()) {
            if (search.getRejectedCount() > 0) {
                throw new ApiException(HttpStatus.CONFLICT, "LIMIT_REACHED", LIMIT_MESSAGE);
            }
            throw new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, "NO_PLACES",
                    "In deiner Nähe wurden keine passenden Orte gefunden. "
                            + "Versuche es mit mehr Zeit oder einem anderen Ort.");
        }
        List<Place> selection = selectForLlm(candidates);

        List<Interest> favorites = questRepository.findFavoriteCategories(userId, QuestStatus.ABGESCHLOSSEN,
                PageRequest.of(0, 3));
        LlmQuest answer = questGenerator.generate(new QuestGenerator.Context(selection,
                search.getCurrentTimeMinutes(), search.getCurrentBudget(), search.getGroupSize(), search.getMood(),
                allowedSettings, weather, user.getInterests(), favorites, LocalDateTime.now(zone)));

        Place place = selection.stream().filter(p -> p.id().equals(answer.placeId())).findFirst().orElseThrow();
        Quest quest = new Quest(user, search, answer.title(), answer.description(), place, answer.steps(),
                answer.durationMinutes(), answer.costPerPerson(), answer.difficulty(), answer.setting(),
                Levels.xpFor(answer.difficulty(), search.getGroupSize()), search.getGroupSize());
        quest.setWeather(weather.isPresent(), weather.map(WeatherInfo::shortText).orElse(null),
                raining && answer.setting() == Setting.DRAUSSEN);
        return QuestDto.of(questRepository.save(quest));
    }

    private static void validateNewSearch(GenerateRequest r) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (r.lat() == null || r.lon() == null) {
            errors.put("location", "Bitte gib einen Ort ein.");
        }
        if (r.timeMinutes() == null || !TIME_OPTIONS.contains(r.timeMinutes())) {
            errors.put("timeMinutes", "Bitte wähle, wie viel Zeit du hast.");
        }
        if (r.budgetPerPerson() == null || r.budgetPerPerson() % 5 != 0) {
            errors.put("budgetPerPerson", "Das Budget muss zwischen 0 und 50 € in 5-€-Schritten liegen.");
        }
        if (r.groupSize() == null) {
            errors.put("groupSize", "Die Gruppe muss aus 1 bis 10 Personen bestehen.");
        }
        if (r.mood() == null) {
            errors.put("mood", "Wähle noch deine Stimmung.");
        }
        if (r.setting() == null) {
            errors.put("setting", "Bitte wähle drinnen, draußen oder egal.");
        }
        if (!errors.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION", errors.values().iterator().next(), errors);
        }
    }

    /** Bei "Egal" und Regen ist nur DRINNEN gueltig. */
    static Set<Setting> allowedSettings(Setting choice, boolean raining) {
        return switch (choice) {
            case DRINNEN -> EnumSet.of(Setting.DRINNEN);
            case DRAUSSEN -> EnumSet.of(Setting.DRAUSSEN);
            case EGAL -> raining ? EnumSet.of(Setting.DRINNEN) : EnumSet.of(Setting.DRINNEN, Setting.DRAUSSEN);
        };
    }

    private List<Place> findCandidates(User user, QuestSearch search, int radius, Set<Setting> allowedSettings) {
        List<Place> places;
        try {
            places = placesProvider.findPlaces(search.getLat(), search.getLon(), radius, user.getInterests());
        } catch (ExternalServiceException e) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "PLACES_UNAVAILABLE",
                    "Orte konnten gerade nicht geladen werden. Bitte versuche es noch einmal.");
        }
        Set<String> excluded = new HashSet<>(questRepository.findPlaceIdsBySearch(search.getId()));
        excluded.addAll(questRepository.findPlaceIdsWithTagSince(user.getId(), RatingTag.ORT_GESCHLOSSEN,
                Instant.now().minus(Duration.ofDays(30))));
        LocalDateTime now = LocalDateTime.now(zone);
        boolean indoorAllowed = allowedSettings.contains(Setting.DRINNEN);
        boolean outdoorAllowed = allowedSettings.contains(Setting.DRAUSSEN);

        return places.stream()
                .filter(p -> !excluded.contains(p.id()))
                .filter(p -> p.distanceMeters() <= radius)
                .filter(p -> p.indoor() ? indoorAllowed : outdoorAllowed)
                .filter(p -> !OpeningHours.isOpen(p.openingHours(), now).equals(Optional.of(false)))
                .toList();
    }

    /** Hoechstens 12 Orte (kuerzerer Prompt, schnellere Antwort): aus den naechsten 60 zufaellig, moeglichst gemischte Kategorien. */
    private List<Place> selectForLlm(List<Place> candidates) {
        List<Place> nearest = new ArrayList<>(candidates.stream()
                .sorted(Comparator.comparingInt(Place::distanceMeters)).limit(60).toList());
        Collections.shuffle(nearest, random);
        Map<Interest, Deque<Place>> byCategory = new LinkedHashMap<>();
        nearest.forEach(p -> byCategory.computeIfAbsent(p.category(), c -> new ArrayDeque<>()).add(p));

        List<Place> selection = new ArrayList<>();
        while (selection.size() < MAX_PLACES_FOR_LLM && !byCategory.isEmpty()) {
            Iterator<Deque<Place>> it = byCategory.values().iterator();
            while (it.hasNext() && selection.size() < MAX_PLACES_FOR_LLM) {
                Deque<Place> queue = it.next();
                selection.add(queue.poll());
                if (queue.isEmpty()) {
                    it.remove();
                }
            }
        }
        return selection;
    }

    @Transactional
    public RejectResponse reject(long userId, long questId, RejectReason reason) {
        Quest quest = load(userId, questId);
        if (quest.getStatus() != QuestStatus.VORGESCHLAGEN) {
            throw new ApiException(HttpStatus.CONFLICT, "INVALID_STATUS", "Diese Quest kann nicht abgelehnt werden.");
        }
        quest.reject(reason);
        QuestSearch search = quest.getSearch();
        search.registerRejection(reason);
        return new RejectResponse(search.getId(), search.getRejectedCount(), QuestSearch.MAX_REJECTIONS,
                search.isLimitReached());
    }

    // ---------------------------------------------------------------- US-06: Quest durchfuehren

    @Transactional
    public QuestDto start(long userId, long questId) {
        Quest quest = load(userId, questId);
        if (quest.getStatus() == QuestStatus.AKTIV) {
            return QuestDto.of(quest);
        }
        if (quest.getStatus() != QuestStatus.VORGESCHLAGEN) {
            throw new ApiException(HttpStatus.CONFLICT, "INVALID_STATUS", "Diese Quest kann nicht gestartet werden.");
        }
        if (questRepository.existsByUserIdAndStatus(userId, QuestStatus.AKTIV)) {
            throw new ApiException(HttpStatus.CONFLICT, "ACTIVE_QUEST", "Du hast bereits eine aktive Quest.");
        }
        quest.start(Instant.now());
        return QuestDto.of(quest);
    }

    @Transactional
    public QuestDto setStep(long userId, long questId, int nr, boolean done) {
        Quest quest = loadActive(userId, questId);
        if (nr < 1 || nr > quest.getSteps().size()) {
            throw ApiException.notFound();
        }
        quest.getSteps().get(nr - 1).setDone(done);
        return QuestDto.of(quest);
    }

    @Transactional
    public QuestDto cancel(long userId, long questId) {
        Quest quest = loadActive(userId, questId);
        quest.cancel(Instant.now(), false);
        return QuestDto.of(quest);
    }

    /** Aktive Quest inkl. einmaligem Hinweis, falls eine Quest nach 24 Stunden automatisch beendet wurde. */
    @Transactional
    public ActiveResponse active(long userId) {
        expireOldQuests();
        String autoEndedTitle = null;
        for (Quest q : questRepository.findByUserIdAndAutoEndedTrueAndAutoEndNoticeShownFalseOrderByEndedAtDesc(userId)) {
            if (autoEndedTitle == null) {
                autoEndedTitle = q.getTitle();
            }
            q.markAutoEndNoticeShown();
        }
        QuestDto active = questRepository.findFirstByUserIdAndStatus(userId, QuestStatus.AKTIV)
                .map(QuestDto::of).orElse(null);
        return new ActiveResponse(active, autoEndedTitle);
    }

    @Scheduled(fixedDelay = 600_000, initialDelay = 30_000)
    @Transactional
    public void expireOldQuests() {
        Instant now = Instant.now();
        List<Quest> expired = questRepository.findByStatusAndStartedAtBefore(QuestStatus.AKTIV,
                now.minus(MAX_ACTIVE_DURATION));
        expired.forEach(q -> q.cancel(now, true));
        if (!expired.isEmpty()) {
            log.info("{} Quest(s) nach 24 Stunden automatisch beendet", expired.size());
        }
    }

    // ---------------------------------------------------------------- US-07: Abschliessen

    @Transactional
    public CompleteResponse complete(long userId, long questId, CompleteRequest request) {
        Quest quest = loadActive(userId, questId);
        if (!quest.allStepsDone()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "STEPS_OPEN", "Hake zuerst alle Schritte ab.");
        }
        Instant now = Instant.now();
        if (Duration.between(quest.getStartedAt(), now).compareTo(MIN_QUEST_DURATION) < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "TOO_FAST",
                    "Du hast die Quest gerade erst gestartet. Nimm dir Zeit, sie wirklich zu erleben!");
        }
        String comment = request.comment() == null || request.comment().isBlank() ? null : request.comment().trim();
        quest.complete(now, request.stars(), request.tags() == null ? Set.of() : request.tags(), comment);

        User user = quest.getUser();
        int levelBefore = Levels.levelFor(user.getTotalXp());
        user.addXp(quest.getXp());
        int level = Levels.levelFor(user.getTotalXp());
        return new CompleteResponse(quest.getXp(), user.getTotalXp(), level, level > levelBefore,
                Levels.minXpFor(level), Levels.minXpFor(level + 1));
    }

    // ---------------------------------------------------------------- US-09: Historie

    @Transactional(readOnly = true)
    public HistoryPage history(long userId, String status, int page) {
        Collection<QuestStatus> statuses = switch (status == null ? "ALLE" : status) {
            case "ABGESCHLOSSEN" -> List.of(QuestStatus.ABGESCHLOSSEN);
            case "ABGEBROCHEN" -> List.of(QuestStatus.ABGEBROCHEN);
            case "ALLE" -> List.of(QuestStatus.ABGESCHLOSSEN, QuestStatus.ABGEBROCHEN);
            default -> throw ApiException.field("status", "Ungültiger Filter.");
        };
        Slice<Quest> slice = questRepository.findByUserIdAndStatusInOrderByEndedAtDescIdDesc(userId, statuses,
                PageRequest.of(Math.max(0, page), HISTORY_PAGE_SIZE));
        List<HistoryItem> items = slice.getContent().stream()
                .map(q -> new HistoryItem(q.getId(), q.getTitle(), q.getEndedAt(), q.getPlaceName(), q.getStatus(),
                        q.getStatus() == QuestStatus.ABGESCHLOSSEN ? q.getXp() : 0, q.getStars()))
                .collect(Collectors.toList());
        return new HistoryPage(items, slice.hasNext());
    }

    @Transactional(readOnly = true)
    public QuestDto get(long userId, long questId) {
        return QuestDto.of(load(userId, questId));
    }

    private Quest load(long userId, long questId) {
        return questRepository.findByIdAndUserId(questId, userId).orElseThrow(ApiException::notFound);
    }

    private Quest loadActive(long userId, long questId) {
        Quest quest = load(userId, questId);
        if (quest.getStatus() != QuestStatus.AKTIV) {
            throw new ApiException(HttpStatus.CONFLICT, "NOT_ACTIVE", "Diese Quest ist nicht mehr aktiv.");
        }
        return quest;
    }
}
