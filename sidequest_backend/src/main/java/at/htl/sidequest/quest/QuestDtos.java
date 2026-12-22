package at.htl.sidequest.quest;

import at.htl.sidequest.domain.*;
import jakarta.validation.constraints.*;

import java.time.Instant;
import java.util.List;
import java.util.Set;

public final class QuestDtos {

    private QuestDtos() {
    }

    /**
     * Angaben aus US-03. Wird {@code searchId} mitgeschickt, wird die bestehende Suche fortgesetzt
     * (neue Quest nach "Andere Quest") und die uebrigen Felder werden ignoriert.
     */
    public record GenerateRequest(
            @DecimalMin(value = "-90", message = "Ungültiger Standort.")
            @DecimalMax(value = "90", message = "Ungültiger Standort.") Double lat,
            @DecimalMin(value = "-180", message = "Ungültiger Standort.")
            @DecimalMax(value = "180", message = "Ungültiger Standort.") Double lon,
            Integer timeMinutes,
            @Min(value = 0, message = "Das Budget muss zwischen 0 und 50 € liegen.")
            @Max(value = 50, message = "Das Budget muss zwischen 0 und 50 € liegen.") Integer budgetPerPerson,
            @Min(value = 1, message = "Die Gruppe muss aus 1 bis 10 Personen bestehen.")
            @Max(value = 10, message = "Die Gruppe muss aus 1 bis 10 Personen bestehen.") Integer groupSize,
            Mood mood,
            Setting setting,
            Long searchId) {
    }

    public record RejectRequest(RejectReason reason) {
    }

    public record RejectResponse(long searchId, int rejectedCount, int maxRejections, boolean limitReached) {
    }

    public record StepRequest(@NotNull(message = "done fehlt.") Boolean done) {
    }

    public record CompleteRequest(
            @NotNull(message = "Bitte vergib 1 bis 5 Sterne.")
            @Min(value = 1, message = "Bitte vergib 1 bis 5 Sterne.")
            @Max(value = 5, message = "Bitte vergib 1 bis 5 Sterne.") Integer stars,
            Set<RatingTag> tags,
            @Size(max = 300, message = "Der Kommentar darf höchstens 300 Zeichen lang sein.") String comment) {
    }

    public record CompleteResponse(int xpEarned, long totalXp, int level, boolean levelUp,
                                   long levelStartXp, long nextLevelXp) {
    }

    public record PlaceDto(String id, String name, Interest category, String categoryLabel, String typeLabel,
                           double lat, double lon, int distanceMeters) {
    }

    public record QuestWeatherDto(boolean available, String text, boolean rainWarning) {
    }

    public record StepDto(int nr, String text, boolean done) {
    }

    public record RatingDto(int stars, Set<RatingTag> tags, String comment) {
    }

    public record QuestDto(long id, long searchId, QuestStatus status, String title, String description,
                           PlaceDto place, int durationMinutes, double costPerPerson, int difficulty,
                           Setting setting, int xp, int groupSize, QuestWeatherDto weather, List<StepDto> steps,
                           Instant createdAt, Instant startedAt, Instant endedAt, RatingDto rating) {

        static QuestDto of(Quest q) {
            List<StepDto> steps = new java.util.ArrayList<>();
            for (int i = 0; i < q.getSteps().size(); i++) {
                QuestStep step = q.getSteps().get(i);
                steps.add(new StepDto(i + 1, step.getText(), step.isDone()));
            }
            RatingDto rating = q.getStars() == null ? null
                    : new RatingDto(q.getStars(), Set.copyOf(q.getRatingTags()), q.getComment());
            return new QuestDto(q.getId(), q.getSearch().getId(), q.getStatus(), q.getTitle(), q.getDescription(),
                    new PlaceDto(q.getPlaceId(), q.getPlaceName(), q.getPlaceCategory(),
                            q.getPlaceCategory().getLabel(), q.getPlaceTypeLabel(), q.getPlaceLat(), q.getPlaceLon(),
                            q.getDistanceMeters()),
                    q.getDurationMinutes(), q.getCostPerPerson(), q.getDifficulty(), q.getSetting(), q.getXp(),
                    q.getGroupSize(), new QuestWeatherDto(q.isWeatherAvailable(), q.getWeatherText(), q.isRainWarning()),
                    steps, q.getCreatedAt(), q.getStartedAt(), q.getEndedAt(), rating);
        }
    }

    public record ActiveResponse(QuestDto quest, String autoEndedTitle) {
    }

    public record HistoryItem(long id, String title, Instant date, String placeName, QuestStatus status,
                              int xpEarned, Integer stars) {
    }

    public record HistoryPage(List<HistoryItem> items, boolean hasMore) {
    }
}
