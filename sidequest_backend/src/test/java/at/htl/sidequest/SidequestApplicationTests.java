package at.htl.sidequest;

import at.htl.sidequest.domain.Interest;
import at.htl.sidequest.external.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

import java.time.LocalTime;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Spielt den kompletten Produkt-Loop mit gefaelschten externen Diensten durch. */
@SpringBootTest
@AutoConfigureMockMvc
class SidequestApplicationTests {

    /** Antworten, die das gefaelschte LLM der Reihe nach liefert. */
    static final Deque<String> LLM_ANSWERS = new ArrayDeque<>();
    static boolean raining = false;

    @TestConfiguration
    static class FakeServices {
        @Bean
        @Primary
        PlacesProvider fakePlaces() {
            return (lat, lon, radius, interests) -> List.of(
                    new Place("n1", "Pöstlingberg", Interest.NATUR, "Gipfel", false, 48.32, 14.26, 2300, null),
                    new Place("n2", "Lentos", Interest.KULTUR, "Museum", true, 48.30, 14.29, 600, "24/7"),
                    new Place("n3", "Donaulände", Interest.NATUR, "Park", false, 48.31, 14.28, 400, null));
        }

        @Bean
        @Primary
        WeatherProvider fakeWeather() {
            return (lat, lon) -> Optional.of(new WeatherInfo(14, "bewölkt", raining, LocalTime.of(18, 12)));
        }

        @Bean
        @Primary
        LlmClient fakeLlm() {
            return (messages, schema, timeout) -> {
                String answer = LLM_ANSWERS.poll();
                if (answer == null) {
                    throw new ExternalServiceException("keine Antwort");
                }
                return answer;
            };
        }
    }

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @BeforeEach
    void reset() {
        LLM_ANSWERS.clear();
        raining = false;
    }

    private static String quest(String title, String placeId, int duration, double cost, int difficulty, String setting) {
        return """
                {"title":"%s","description":"Eine kurze Quest.","placeId":"%s",
                 "steps":["Schritt eins","Schritt zwei","Schritt drei","Schritt vier"],
                 "durationMinutes":%d,"costPerPerson":%s,"difficulty":%d,"setting":"%s"}"""
                .formatted(title, placeId, duration, cost, difficulty, setting);
    }

    private JsonNode json(MvcResult result) throws Exception {
        return at.htl.sidequest.external.Http.JSON.readTree(result.getResponse().getContentAsString());
    }

    private String register(String name) throws Exception {
        MvcResult r = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\":\"" + name + "\",\"email\":\"" + name + "@Beispiel.at\",\"password\":\"sonne2026\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.onboardingDone").value(false))
                .andReturn();
        return "Bearer " + json(r).path("token").asString();
    }

    @Test
    void registerValidationAndLogin() throws Exception {
        register("lena_14");

        // gleiche E-Mail (andere Schreibweise) und gleicher Name
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\":\"LENA_14\",\"email\":\"LENA_14@beispiel.at\",\"password\":\"sonne2026\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").value("Diese E-Mail-Adresse wird bereits verwendet."))
                .andExpect(jsonPath("$.fieldErrors.displayName").value("Dieser Name ist schon vergeben."));

        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\":\"x\",\"email\":\"kaputt\",\"password\":\"kurz\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.displayName").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());

        String hash = jdbc.queryForObject("select password_hash from app_user where display_name = 'lena_14'", String.class);
        assertThat(hash).startsWith("$2").doesNotContain("sonne2026");

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"lena_14@beispiel.at\",\"password\":\"falsch123\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("E-Mail oder Passwort ist falsch."));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"Lena_14@beispiel.at\",\"password\":\"sonne2026\"}"))
                .andExpect(status().isOk());

        mvc.perform(get("/api/users/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/users/me").header("Authorization", "Bearer kaputt")).andExpect(status().isUnauthorized());
    }

    @Test
    void fullQuestLoop() throws Exception {
        String token = register("jonas");

        mvc.perform(put("/api/users/me/preferences").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"interests\":[],\"mobility\":[\"ZU_FUSS\"],\"defaultBudget\":10}"))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/users/me/preferences").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"interests\":[\"NATUR\",\"KULTUR\"],\"mobility\":[\"ZU_FUSS\",\"OEFFIS\"],\"defaultBudget\":10}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.onboardingDone").value(true));

        String form = "{\"lat\":48.3059,\"lon\":14.2862,\"timeMinutes\":120,\"budgetPerPerson\":10,"
                + "\"groupSize\":3,\"mood\":\"ABENTEUERLUSTIG\",\"setting\":\"EGAL\"}";

        // 1. Antwort ungueltig (erfundener Ort, zu teuer), 2. Antwort gueltig
        LLM_ANSWERS.add(quest("Chase the Sunset", "erfunden", 120, 25, 2, "DRAUSSEN"));
        LLM_ANSWERS.add(quest("Chase the Sunset", "n1", 120, 8, 2, "DRAUSSEN"));
        MvcResult generated = mvc.perform(post("/api/quests/generate").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(form))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("VORGESCHLAGEN"))
                .andExpect(jsonPath("$.xp").value(350))
                .andExpect(jsonPath("$.place.name").value("Pöstlingberg"))
                .andExpect(jsonPath("$.weather.text").value("14 °C, bewölkt"))
                .andReturn();
        long firstId = json(generated).path("id").asLong();
        long searchId = json(generated).path("searchId").asLong();

        // Ablehnen wegen "Zu teuer": naechste Anfrage nur noch 5 Euro, Poestlingberg ausgeschlossen
        mvc.perform(post("/api/quests/" + firstId + "/reject").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"ZU_TEUER\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rejectedCount").value(1))
                .andExpect(jsonPath("$.limitReached").value(false));
        assertThat(jdbc.queryForObject("select reject_reason from quest where id = ?", String.class, firstId))
                .isEqualTo("ZU_TEUER");

        LLM_ANSWERS.add(quest("Nochmal Berg", "n1", 60, 3, 1, "DRAUSSEN"));   // Ort schon abgelehnt
        LLM_ANSWERS.add(quest("Donau-Picknick", "n3", 60, 8, 1, "DRAUSSEN")); // ueber 5 Euro
        LLM_ANSWERS.add(quest("Donau-Picknick", "n3", 60, 3, 1, "DRAUSSEN"));
        MvcResult second = mvc.perform(post("/api/quests/generate").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"searchId\":" + searchId + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Donau-Picknick"))
                .andExpect(jsonPath("$.xp").value(200))
                .andReturn();
        long questId = json(second).path("id").asLong();

        // Starten, zweite Generierung waehrend aktiver Quest verboten
        mvc.perform(post("/api/quests/" + questId + "/start").header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("AKTIV"));
        mvc.perform(post("/api/quests/generate").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(form))
                .andExpect(status().isConflict());

        // Schritte abhaken; abschliessen erst wenn alle erledigt
        for (int nr = 1; nr <= 3; nr++) {
            mvc.perform(patch("/api/quests/" + questId + "/steps/" + nr).header("Authorization", token)
                            .contentType(MediaType.APPLICATION_JSON).content("{\"done\":true}"))
                    .andExpect(status().isOk());
        }
        String rating = "{\"stars\":4,\"tags\":[\"SUPER_IDEE\"],\"comment\":\"Aussicht war genial.\"}";
        mvc.perform(post("/api/quests/" + questId + "/complete").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(rating))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("STEPS_OPEN"));
        mvc.perform(patch("/api/quests/" + questId + "/steps/4").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"done\":true}"))
                .andExpect(status().isOk());

        mvc.perform(get("/api/quests/active").header("Authorization", token))
                .andExpect(jsonPath("$.quest.id").value(questId))
                .andExpect(jsonPath("$.quest.steps[3].done").value(true));

        // weniger als 10 Minuten
        mvc.perform(post("/api/quests/" + questId + "/complete").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(rating))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("TOO_FAST"));

        jdbc.update("update quest set started_at = started_at - interval '15' minute where id = ?", questId);
        mvc.perform(post("/api/quests/" + questId + "/complete").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(rating))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.xpEarned").value(200))
                .andExpect(jsonPath("$.totalXp").value(200))
                .andExpect(jsonPath("$.level").value(1))
                .andExpect(jsonPath("$.nextLevelXp").value(500));
        // zweites Mal: keine doppelten XP
        mvc.perform(post("/api/quests/" + questId + "/complete").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(rating))
                .andExpect(status().isConflict());

        mvc.perform(get("/api/users/me/profile").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalXp").value(200))
                .andExpect(jsonPath("$.questsTotal").value(1))
                .andExpect(jsonPath("$.questsThisWeek").value(1))
                .andExpect(jsonPath("$.weekStreak").value(1))
                .andExpect(jsonPath("$.favoriteCategory").value("Natur & Outdoor"));

        mvc.perform(get("/api/quests/history?status=ALLE&page=0").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].stars").value(4))
                .andExpect(jsonPath("$.hasMore").value(false));
        mvc.perform(get("/api/quests/history?status=ABGEBROCHEN&page=0").header("Authorization", token))
                .andExpect(jsonPath("$.items.length()").value(0));
    }

    @Test
    void rainForcesIndoorAndAutoEndAfter24Hours() throws Exception {
        String token = register("sarah");
        raining = true;
        String form = "{\"lat\":48.3,\"lon\":14.28,\"timeMinutes\":60,\"budgetPerPerson\":0,"
                + "\"groupSize\":1,\"mood\":\"ENTSPANNT\",\"setting\":\"EGAL\"}";

        // draussen bei Regen ungueltig, Kosten > 0 bei "Gratis" ungueltig
        LLM_ANSWERS.add(quest("Regenspaziergang", "n3", 60, 0, 1, "DRAUSSEN"));
        LLM_ANSWERS.add(quest("Museum gratis", "n2", 60, 2, 1, "DRINNEN"));
        LLM_ANSWERS.add(quest("Museum gratis", "n2", 60, 0, 1, "DRINNEN"));
        MvcResult r = mvc.perform(post("/api/quests/generate").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(form))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.setting").value("DRINNEN"))
                .andExpect(jsonPath("$.xp").value(150))
                .andReturn();
        long questId = json(r).path("id").asLong();

        // Drei ungueltige Antworten -> Fehler
        LLM_ANSWERS.add("kein json");
        LLM_ANSWERS.add("{}");
        LLM_ANSWERS.add("{}");
        mvc.perform(post("/api/quests/generate").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(form))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.code").value("LLM_FAILED"));

        mvc.perform(post("/api/quests/" + questId + "/start").header("Authorization", token))
                .andExpect(status().isOk());
        jdbc.update("update quest set started_at = started_at - interval '25' hour where id = ?", questId);
        mvc.perform(get("/api/quests/active").header("Authorization", token))
                .andExpect(jsonPath("$.quest").isEmpty())
                .andExpect(jsonPath("$.autoEndedTitle").value("Museum gratis"));
        mvc.perform(get("/api/quests/active").header("Authorization", token))
                .andExpect(jsonPath("$.autoEndedTitle").isEmpty());
        mvc.perform(get("/api/quests/history?status=ABGEBROCHEN").header("Authorization", token))
                .andExpect(jsonPath("$.items[0].xpEarned").value(0));
    }

    @Test
    void rejectLimit() throws Exception {
        String token = register("marco");
        String form = "{\"lat\":48.3,\"lon\":14.28,\"timeMinutes\":120,\"budgetPerPerson\":20,"
                + "\"groupSize\":2,\"mood\":\"GESELLIG\",\"setting\":\"EGAL\"}";
        LLM_ANSWERS.add(quest("Quest A", "n1", 60, 0, 1, "DRAUSSEN"));
        long id = json(mvc.perform(post("/api/quests/generate").header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON).content(form)).andReturn()).path("id").asLong();
        mvc.perform(post("/api/quests/" + id + "/reject").header("Authorization", token))
                .andExpect(status().isOk());
        long searchId = json(mvc.perform(get("/api/quests/" + id).header("Authorization", token)).andReturn())
                .path("searchId").asLong();

        LLM_ANSWERS.add(quest("Quest B", "n2", 60, 0, 1, "DRINNEN"));
        id = json(mvc.perform(post("/api/quests/generate").header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"searchId\":" + searchId + "}")).andReturn())
                .path("id").asLong();
        mvc.perform(post("/api/quests/" + id + "/reject").header("Authorization", token)).andExpect(status().isOk());

        LLM_ANSWERS.add(quest("Quest C", "n3", 60, 0, 1, "DRAUSSEN"));
        id = json(mvc.perform(post("/api/quests/generate").header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"searchId\":" + searchId + "}")).andReturn())
                .path("id").asLong();
        mvc.perform(post("/api/quests/" + id + "/reject").header("Authorization", token)).andExpect(status().isOk());

        // alle drei Orte abgelehnt -> keine weiteren Orte
        mvc.perform(post("/api/quests/generate").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"searchId\":" + searchId + "}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("LIMIT_REACHED"));
    }
}
