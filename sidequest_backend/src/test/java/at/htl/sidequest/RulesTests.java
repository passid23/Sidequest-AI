package at.htl.sidequest;

import at.htl.sidequest.domain.Setting;
import at.htl.sidequest.external.Http;
import at.htl.sidequest.external.OpeningHours;
import at.htl.sidequest.quest.Levels;
import at.htl.sidequest.quest.QuestValidator;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class RulesTests {

    @Test
    void levelsMatchTable() {
        assertThat(Levels.minXpFor(1)).isZero();
        assertThat(Levels.minXpFor(2)).isEqualTo(500);
        assertThat(Levels.minXpFor(3)).isEqualTo(1500);
        assertThat(Levels.minXpFor(4)).isEqualTo(3000);
        assertThat(Levels.minXpFor(5)).isEqualTo(5000);
        assertThat(Levels.levelFor(0)).isEqualTo(1);
        assertThat(Levels.levelFor(499)).isEqualTo(1);
        assertThat(Levels.levelFor(500)).isEqualTo(2);
        assertThat(Levels.levelFor(2350)).isEqualTo(3);
        assertThat(Levels.levelFor(3000)).isEqualTo(4);
    }

    @Test
    void xp() {
        assertThat(Levels.xpFor(1, 1)).isEqualTo(150);
        assertThat(Levels.xpFor(2, 3)).isEqualTo(350);
        assertThat(Levels.xpFor(3, 2)).isEqualTo(500);
    }

    @Test
    void openingHours() {
        LocalDateTime mondayNoon = LocalDateTime.of(2026, 10, 19, 12, 0);
        LocalDateTime sundayNoon = LocalDateTime.of(2026, 10, 25, 12, 0);
        LocalDateTime mondayNight = LocalDateTime.of(2026, 10, 19, 22, 0);

        assertThat(OpeningHours.isOpen("Mo-Fr 08:00-18:00; Sa 09:00-12:00", mondayNoon)).contains(true);
        assertThat(OpeningHours.isOpen("Mo-Fr 08:00-18:00; Sa 09:00-12:00", mondayNight)).contains(false);
        assertThat(OpeningHours.isOpen("Mo-Fr 08:00-18:00; Sa 09:00-12:00", sundayNoon)).contains(false);
        assertThat(OpeningHours.isOpen("Mo-Su 10:00-14:00,17:00-23:00", mondayNight)).contains(true);
        assertThat(OpeningHours.isOpen("Fr-Mo 18:00-02:00", mondayNight)).contains(true);
        assertThat(OpeningHours.isOpen("24/7", mondayNight)).contains(true);
        assertThat(OpeningHours.isOpen("Mo-Fr 08:00-18:00; Mo off", mondayNoon)).contains(false);
        assertThat(OpeningHours.isOpen("sunrise-sunset", mondayNoon)).isEqualTo(Optional.empty());
        assertThat(OpeningHours.isOpen(null, mondayNoon)).isEqualTo(Optional.empty());
    }

    @Test
    void stepNumberingIsRemoved() {
        var answer = Http.JSON.readTree("""
                {"title": "Café-Tour", "description": "Ab ins Café.", "placeId": "node/1",
                 "steps": ["Schritt 1: Hingehen", "2. Bestellen", "Genießen"], "durationMinutes": 60,
                 "costPerPerson": 5, "difficulty": 1, "setting": "DRINNEN"}""");
        var rules = new QuestValidator.Rules(Set.of("node/1"), 120, 10, Set.of(Setting.DRINNEN));

        var result = QuestValidator.validate(answer, rules);

        assertThat(result.valid()).isTrue();
        assertThat(result.quest().steps()).containsExactly("Hingehen", "Bestellen", "Genießen");
    }

    @Test
    void tooLongTextIsShortenedAtWordBoundary() {
        String step = "Lauft einmal komplett um den Teich herum und zählt dabei alle Enten, die ihr unterwegs seht";

        String shortened = QuestValidator.shorten(step, 80);

        assertThat(shortened).hasSizeLessThanOrEqualTo(80).endsWith("…").doesNotContain("seht");
        assertThat(QuestValidator.shorten("Kurz", 80)).isEqualTo("Kurz");
    }
}
