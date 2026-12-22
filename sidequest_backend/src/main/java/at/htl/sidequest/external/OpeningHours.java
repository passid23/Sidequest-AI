package at.htl.sidequest.external;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Einfacher Parser fuer haeufige OSM-Oeffnungszeiten wie "Mo-Fr 08:00-18:00; Sa 09:00-12:00; Su off".
 * Unbekannte Formate liefern {@link Optional#empty()}: Der Ort wird dann nicht aussortiert.
 */
public final class OpeningHours {

    private static final List<String> DAYS = List.of("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su");
    private static final Pattern RULE = Pattern.compile(
            "^(?:([A-Za-z]{2}(?:\\s*-\\s*[A-Za-z]{2})?(?:\\s*,\\s*[A-Za-z]{2}(?:\\s*-\\s*[A-Za-z]{2})?)*)\\s+)?(.+)$");
    private static final Pattern TIME_RANGE = Pattern.compile("^(\\d{1,2}):(\\d{2})\\s*-\\s*(\\d{1,2}):(\\d{2})\\+?$");

    private OpeningHours() {
    }

    public static Optional<Boolean> isOpen(String openingHours, LocalDateTime now) {
        if (openingHours == null || openingHours.isBlank()) {
            return Optional.empty();
        }
        String value = openingHours.trim();
        if (value.equals("24/7")) {
            return Optional.of(true);
        }
        Map<DayOfWeek, List<LocalTime[]>> schedule = new EnumMap<>(DayOfWeek.class);
        for (String rawRule : value.split(";")) {
            String rule = rawRule.trim();
            if (rule.isEmpty()) {
                continue;
            }
            Matcher m = RULE.matcher(rule);
            if (!m.matches()) {
                return Optional.empty();
            }
            Set<DayOfWeek> days = m.group(1) == null ? EnumSet.allOf(DayOfWeek.class) : parseDays(m.group(1));
            if (days == null) {
                return Optional.empty();
            }
            List<LocalTime[]> ranges = parseRanges(m.group(2).trim());
            if (ranges == null) {
                return Optional.empty();
            }
            // Spaetere Regeln ueberschreiben fruehere fuer dieselben Tage (wie in OSM)
            for (DayOfWeek day : days) {
                schedule.put(day, ranges);
            }
        }
        List<LocalTime[]> today = schedule.get(now.getDayOfWeek());
        if (today == null) {
            return Optional.of(false);
        }
        LocalTime time = now.toLocalTime();
        for (LocalTime[] range : today) {
            boolean open = range[1].isAfter(range[0])
                    ? !time.isBefore(range[0]) && time.isBefore(range[1])
                    : !time.isBefore(range[0]) || time.isBefore(range[1]);
            if (open) {
                return Optional.of(true);
            }
        }
        return Optional.of(false);
    }

    private static Set<DayOfWeek> parseDays(String text) {
        Set<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
        for (String part : text.split(",")) {
            String[] bounds = part.trim().split("\\s*-\\s*");
            int from = DAYS.indexOf(bounds[0]);
            int to = bounds.length > 1 ? DAYS.indexOf(bounds[1]) : from;
            if (from < 0 || to < 0) {
                return null;
            }
            for (int i = from; ; i = (i + 1) % 7) {
                days.add(DayOfWeek.of(i + 1));
                if (i == to) {
                    break;
                }
            }
        }
        return days;
    }

    private static List<LocalTime[]> parseRanges(String text) {
        if (text.equals("off") || text.equals("closed")) {
            return List.of();
        }
        List<LocalTime[]> ranges = new ArrayList<>();
        for (String part : text.split(",")) {
            Matcher m = TIME_RANGE.matcher(part.trim());
            if (!m.matches()) {
                return null;
            }
            ranges.add(new LocalTime[]{toTime(m.group(1), m.group(2)), toTime(m.group(3), m.group(4))});
        }
        return ranges;
    }

    private static LocalTime toTime(String hours, String minutes) {
        int h = Integer.parseInt(hours);
        int min = Integer.parseInt(minutes);
        return h >= 24 ? LocalTime.MAX : LocalTime.of(h, min);
    }
}
