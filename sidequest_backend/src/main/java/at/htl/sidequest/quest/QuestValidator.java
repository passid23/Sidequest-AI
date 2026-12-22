package at.htl.sidequest.quest;

import at.htl.sidequest.domain.Setting;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/** Prueft die Antwort des LLM mit den Regeln aus US-04, Abschnitt 4. */
public final class QuestValidator {

    /** Kleine Modelle nummerieren Schritte gern selbst ("Schritt 1: ...", "1. ..."). */
    private static final Pattern STEP_PREFIX =
            Pattern.compile("^(Schritt\\s*)?\\d+\\s*[:.)-]\\s*", Pattern.CASE_INSENSITIVE);

    /** Gepruefte Antwort des LLM. */
    public record LlmQuest(String title, String description, String placeId, List<String> steps,
                           int durationMinutes, double costPerPerson, int difficulty, Setting setting) {
    }

    /**
     * @param allowedSettings erlaubte Werte fuer "setting" (DRINNEN und/oder DRAUSSEN)
     */
    public record Rules(Set<String> placeIds, int maxMinutes, double maxBudget, Set<Setting> allowedSettings) {
    }

    public record Result(LlmQuest quest, List<String> errors) {
        public boolean valid() {
            return errors.isEmpty();
        }
    }

    private QuestValidator() {
    }

    public static Result validate(JsonNode answer, Rules rules) {
        List<String> errors = new ArrayList<>();
        if (answer == null || !answer.isObject()) {
            return new Result(null, List.of("Die Antwort ist kein JSON-Objekt."));
        }

        String title = shorten(text(answer, "title"), 40);
        if (title == null || title.length() < 3 || title.length() > 40) {
            errors.add("title muss 3 bis 40 Zeichen lang sein.");
        }

        String description = shorten(text(answer, "description"), 200);
        if (description == null || description.isEmpty() || description.length() > 200) {
            errors.add("description ist Pflicht und darf höchstens 200 Zeichen lang sein.");
        }

        String placeId = text(answer, "placeId");
        if (placeId == null || !rules.placeIds().contains(placeId)) {
            errors.add("placeId muss eine ID aus der Ortsliste sein.");
        }

        List<String> steps = new ArrayList<>();
        JsonNode stepsNode = answer.path("steps");
        if (!stepsNode.isArray() || stepsNode.size() < 3 || stepsNode.size() > 6) {
            errors.add("steps muss 3 bis 6 Einträge haben.");
        } else {
            for (JsonNode step : stepsNode) {
                String s = step.isString()
                        ? shorten(STEP_PREFIX.matcher(step.asString().trim()).replaceFirst(""), 80) : null;
                if (s == null || s.isEmpty() || s.length() > 80) {
                    errors.add("Jeder Schritt muss 1 bis 80 Zeichen lang sein.");
                    break;
                }
                steps.add(s);
            }
        }

        JsonNode durationNode = answer.path("durationMinutes");
        int duration = durationNode.isNumber() ? (int) Math.round(durationNode.asDouble()) : -1;
        if (duration <= 0 || duration > rules.maxMinutes()) {
            errors.add("durationMinutes muss größer als 0 und höchstens " + rules.maxMinutes() + " sein.");
        }

        JsonNode costNode = answer.path("costPerPerson");
        double cost = costNode.isNumber() ? costNode.asDouble() : -1;
        if (cost < 0 || cost > rules.maxBudget() + 1e-9) {
            errors.add("costPerPerson muss zwischen 0 und " + rules.maxBudget() + " liegen.");
        }

        JsonNode difficultyNode = answer.path("difficulty");
        int difficulty = difficultyNode.isIntegralNumber() ? difficultyNode.asInt() : -1;
        if (difficulty < 1 || difficulty > 3) {
            errors.add("difficulty muss 1, 2 oder 3 sein.");
        }

        Setting setting = null;
        String settingText = text(answer, "setting");
        if ("DRINNEN".equals(settingText) || "DRAUSSEN".equals(settingText)) {
            setting = Setting.valueOf(settingText);
        }
        if (setting == null || !rules.allowedSettings().contains(setting)) {
            errors.add("setting muss " + String.join(" oder ", rules.allowedSettings().stream().map(Enum::name).sorted().toList()) + " sein.");
        }

        if (!errors.isEmpty()) {
            return new Result(null, errors);
        }
        return new Result(new LlmQuest(title, description, placeId, steps, duration, cost, difficulty, setting), errors);
    }

    /**
     * Kuerzt zu lange Texte an der letzten Wortgrenze, statt die ganze Antwort zu verwerfen. Eine harte
     * Laengengrenze im JSON-Schema schneidet dagegen mitten im Wort ab und bringt kleine Modelle aus dem Tritt.
     */
    public static String shorten(String text, int max) {
        if (text == null || text.length() <= max) {
            return text;
        }
        int cut = text.lastIndexOf(' ', max - 1);
        String shortened = text.substring(0, cut > max / 2 ? cut : max - 1).replaceAll("[\\s,;:.-]+$", "");
        return shortened + "…";
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value != null && value.isString() ? value.asString().trim() : null;
    }
}
