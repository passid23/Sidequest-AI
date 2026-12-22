package at.htl.sidequest.quest;

import at.htl.sidequest.common.ApiException;
import at.htl.sidequest.domain.Interest;
import at.htl.sidequest.domain.Mood;
import at.htl.sidequest.domain.Setting;
import at.htl.sidequest.external.ExternalServiceException;
import at.htl.sidequest.external.Http;
import at.htl.sidequest.external.LlmClient;
import at.htl.sidequest.external.LlmClient.ChatMessage;
import at.htl.sidequest.external.Place;
import at.htl.sidequest.external.WeatherInfo;
import at.htl.sidequest.quest.QuestValidator.LlmQuest;
import at.htl.sidequest.quest.QuestValidator.Result;
import at.htl.sidequest.quest.QuestValidator.Rules;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Laesst das LLM aus echten Orten eine Quest bauen. Ungueltige Antworten werden bis zu zwei weitere Male
 * nachgefragt; nach der eingestellten Zeit
 * ({@code sidequest.generation.timeout-seconds}) wird abgebrochen.
 */
@Component
public class QuestGenerator {

    private static final Logger log = LoggerFactory.getLogger(QuestGenerator.class);
    private static final int MAX_ATTEMPTS = 3;
    public static final String FAILED_MESSAGE =
            "Gerade konnte keine passende Quest erstellt werden. Bitte versuche es noch einmal.";

    private static final String SYSTEM_PROMPT = """
            Du bist der Quest-Designer der App "Sidequest AI". Die App hilft Menschen, weniger am Handy zu \
            hängen und stattdessen etwas in der echten Welt zu erleben. Du erstellst genau EINE kurze, \
            konkrete und motivierende Sidequest.
            Regeln:
            - Erfinde niemals Orte. Wähle genau einen Ort aus der Ortsliste und gib dessen ID als placeId an.
            - Alle Texte auf Deutsch, locker und jugendfreundlich formuliert, sprich die Leute mit "du" bzw. \
            "ihr" an. Keine Emojis.
            - Die Schritte sind konkrete Aufgaben, die man unterwegs abhaken kann, ohne Nummerierung.
            - Halte dich strikt an Zeit, Budget pro Person und drinnen/draußen.
            - Antworte ausschließlich mit einem JSON-Objekt, ohne weiteren Text.""";

    /** Alles, was das LLM fuer eine Quest wissen muss. */
    public record Context(List<Place> places, int timeMinutes, double budget, int groupSize, Mood mood,
                          Set<Setting> allowedSettings, Optional<WeatherInfo> weather, Set<Interest> interests,
                          List<Interest> favoriteCategories, LocalDateTime now) {
    }

    private final LlmClient llmClient;
    private final Duration timeout;

    public QuestGenerator(LlmClient llmClient,
                          @Value("${sidequest.generation.timeout-seconds:90}") int timeoutSeconds) {
        this.llmClient = llmClient;
        this.timeout = Duration.ofSeconds(timeoutSeconds);
    }

    public LlmQuest generate(Context ctx) {
        Instant deadline = Instant.now().plus(timeout);
        Rules rules = new Rules(ctx.places().stream().map(Place::id).collect(Collectors.toSet()),
                ctx.timeMinutes(), ctx.budget(), ctx.allowedSettings());
        JsonNode schema = schema(ctx);

        List<ChatMessage> messages = new ArrayList<>();
        messages.add(new ChatMessage("system", SYSTEM_PROMPT));
        messages.add(new ChatMessage("user", buildPrompt(ctx)));

        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            Duration remaining = Duration.between(Instant.now(), deadline);
            if (remaining.toMillis() < 500) {
                break;
            }
            String answer;
            try {
                answer = llmClient.chat(messages, schema, remaining);
            } catch (ExternalServiceException e) {
                log.warn("LLM-Aufruf fehlgeschlagen (Versuch {}): {}", attempt, e.getMessage());
                break;
            }
            Result result;
            try {
                result = QuestValidator.validate(Http.JSON.readTree(answer), rules);
            } catch (RuntimeException e) {
                result = new Result(null, List.of("Die Antwort ist kein gültiges JSON."));
            }
            if (result.valid()) {
                return result.quest();
            }
            log.info("Ungültige LLM-Antwort (Versuch {}): {}", attempt, result.errors());
            messages.add(new ChatMessage("assistant", answer));
            messages.add(new ChatMessage("user", "Deine Antwort war ungültig: " + String.join(" ", result.errors())
                    + " Antworte erneut nur mit einem gültigen JSON-Objekt."));
        }
        throw new ApiException(HttpStatus.BAD_GATEWAY, "LLM_FAILED", FAILED_MESSAGE);
    }

    static String buildPrompt(Context ctx) {
        StringBuilder p = new StringBuilder("Angaben:\n");
        p.append("- Verfügbare Zeit: ").append(ctx.timeMinutes()).append(" Minuten\n");
        if (ctx.budget() <= 0) {
            p.append("- Budget: Gratis. costPerPerson muss 0 sein.\n");
        } else {
            p.append("- Budget pro Person: höchstens ").append(euro(ctx.budget())).append('\n');
        }
        p.append("- Gruppengröße: ").append(ctx.groupSize() == 1 ? "1 Person (allein)" : ctx.groupSize() + " Personen")
                .append('\n');
        p.append("- Stimmung: ").append(ctx.mood().getLabel()).append('\n');
        p.append("- Interessen: ").append(labels(ctx.interests())).append('\n');
        if (!ctx.favoriteCategories().isEmpty()) {
            p.append("- Lieblingskategorien (gut bewertet): ").append(labels(ctx.favoriteCategories())).append('\n');
        }
        p.append("- Uhrzeit: ").append(ctx.now().format(DateTimeFormatter.ofPattern("EEEE, HH:mm", Locale.GERMAN)))
                .append('\n');
        ctx.weather().ifPresentOrElse(w -> {
            p.append("- Wetter: ").append(w.shortText()).append(w.raining() ? ", es regnet" : ", kein Regen");
            if (w.sunset() != null) {
                p.append(", Sonnenuntergang um ").append(w.sunset().format(DateTimeFormatter.ofPattern("HH:mm")));
            }
            p.append('\n');
        }, () -> p.append("- Wetter: unbekannt\n"));
        p.append("- setting muss ").append(ctx.allowedSettings().size() == 1
                ? "\"" + ctx.allowedSettings().iterator().next() + "\" sein"
                : "\"DRINNEN\" oder \"DRAUSSEN\" sein").append('\n');

        p.append("\nOrtsliste (ID | Name | Kategorie | Art | Entfernung | drinnen/draußen):\n");
        for (Place place : ctx.places()) {
            p.append(place.id()).append(" | ").append(place.name()).append(" | ").append(place.category().getLabel())
                    .append(" | ").append(place.typeLabel()).append(" | ").append(distance(place.distanceMeters()))
                    .append(" | ").append(place.indoor() ? "drinnen" : "draußen").append('\n');
        }

        p.append("""

                Antworte mit einem JSON-Objekt in diesem Format (nur ein Beispiel, Inhalt und Ort frei wählen):
                {"title": "Der große Kuchen-Check", "description": "Ihr testet die Kuchen im Café und kürt \
                euren Favoriten.", "placeId": "ID aus der Ortsliste", "steps": ["Geht ins Café und schnappt \
                euch einen Fensterplatz", "Bestellt drei verschiedene Kuchen und teilt sie", "Vergebt Noten von \
                1 bis 10 und kürt den Sieger"], "durationMinutes": 60, "costPerPerson": 6, "difficulty": 1, \
                "setting": "DRINNEN"}
                Regeln: title 3 bis 40 Zeichen; description höchstens 200 Zeichen; 3 bis 6 steps mit je höchstens \
                80 Zeichen; durationMinutes ganze Zahl von 1 bis\s""").append(ctx.timeMinutes())
                .append("; costPerPerson in Euro von 0 bis ").append(number(ctx.budget()))
                .append("; difficulty 1 (leicht), 2 (mittel) oder 3 (schwer).");
        return p.toString();
    }

    /** JSON-Schema fuer die strukturierte Ausgabe von Ollama. */
    static JsonNode schema(Context ctx) {
        ObjectNode schema = Http.JSON.createObjectNode();
        schema.put("type", "object");
        ObjectNode props = schema.putObject("properties");
        props.putObject("title").put("type", "string").put("minLength", 3);
        props.putObject("description").put("type", "string");
        var placeEnum = props.putObject("placeId").put("type", "string").putArray("enum");
        ctx.places().forEach(p -> placeEnum.add(p.id()));
        ObjectNode steps = props.putObject("steps").put("type", "array").put("minItems", 3).put("maxItems", 6);
        steps.putObject("items").put("type", "string");
        props.putObject("durationMinutes").put("type", "integer").put("minimum", 1).put("maximum", ctx.timeMinutes());
        props.putObject("costPerPerson").put("type", "number").put("minimum", 0).put("maximum", ctx.budget());
        props.putObject("difficulty").put("type", "integer").putArray("enum").add(1).add(2).add(3);
        var settingEnum = props.putObject("setting").put("type", "string").putArray("enum");
        ctx.allowedSettings().stream().map(Enum::name).sorted().forEach(settingEnum::add);
        var required = schema.putArray("required");
        List.of("title", "description", "placeId", "steps", "durationMinutes", "costPerPerson", "difficulty", "setting")
                .forEach(required::add);
        return schema;
    }

    private static String labels(Collection<Interest> interests) {
        return interests.stream().map(Interest::getLabel).sorted().collect(Collectors.joining(", "));
    }

    private static String distance(int meters) {
        return meters < 1000 ? meters + " m" : String.format(Locale.GERMAN, "%.1f km", meters / 1000.0);
    }

    private static String euro(double value) {
        return number(value) + " €";
    }

    private static String number(double value) {
        return value == Math.floor(value) ? String.valueOf((long) value) : String.format(Locale.ROOT, "%.2f", value);
    }
}
