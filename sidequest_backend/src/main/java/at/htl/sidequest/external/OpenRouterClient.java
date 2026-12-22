package at.htl.sidequest.external;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.time.Duration;
import java.util.List;

/** LLM in der Cloud ueber OpenRouter (POST /chat/completions, OpenAI-kompatibel). */
public class OpenRouterClient implements LlmClient {

    private static final Logger log = LoggerFactory.getLogger(OpenRouterClient.class);

    /** Begrenzt die Antwortlaenge, falls das Modell abschweift; eine Quest braucht etwa 200 bis 300 Tokens. */
    private static final int MAX_TOKENS = 1000;

    /**
     * Diese Schluesselwoerter lehnen manche Anbieter im strikten Modus ab. Die Grenzen stehen auch im Prompt und
     * werden vom QuestValidator geprueft.
     */
    private static final List<String> UNSUPPORTED_KEYWORDS =
            List.of("minLength", "maxLength", "minItems", "maxItems", "minimum", "maximum");

    private final String baseUrl;
    private final String apiKey;
    private final List<String> models;
    private final String userAgent;

    /** @param models Modell-IDs nach Vorrang; ist eines nicht verfuegbar, nimmt OpenRouter das naechste */
    public OpenRouterClient(String baseUrl, String apiKey, List<String> models, String userAgent) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.apiKey = apiKey;
        this.models = List.copyOf(models);
        this.userAgent = userAgent;
    }

    @Override
    public String chat(List<ChatMessage> messages, JsonNode jsonSchema, Duration timeout) {
        ObjectNode request = Http.JSON.createObjectNode();
        ArrayNode modelList = request.putArray("models");
        models.forEach(modelList::add);
        request.put("temperature", 0.8);
        request.put("max_tokens", MAX_TOKENS);
        // Mit Reasoning braucht z. B. Nemotron ueber eine Minute pro Quest oder kommt gar nicht zur Antwort
        request.putObject("reasoning").put("enabled", false);
        request.putObject("response_format").put("type", "json_schema")
                .putObject("json_schema").put("name", "quest").put("strict", true)
                .set("schema", strictSchema(jsonSchema));
        ArrayNode list = request.putArray("messages");
        for (ChatMessage message : messages) {
            list.addObject().put("role", message.role()).put("content", message.content());
        }

        JsonNode response;
        try {
            String body = Http.client(userAgent, timeout).post()
                    .uri(baseUrl + "/chat/completions")
                    .headers(headers -> headers.setBearerAuth(apiKey))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Http.JSON.writeValueAsString(request))
                    .retrieve()
                    .body(String.class);
            response = Http.JSON.readTree(body);
        } catch (RuntimeException e) {
            throw new ExternalServiceException("OpenRouter-Aufruf fehlgeschlagen: " + e.getMessage(), e);
        }
        // Fehler des Modell-Anbieters kommen teilweise mit HTTP 200
        if (response.hasNonNull("error")) {
            throw new ExternalServiceException("OpenRouter meldet einen Fehler: " + response.path("error"));
        }
        JsonNode choice = response.path("choices").path(0);
        JsonNode content = choice.path("message").path("content");
        if (!content.isString() || content.asString().isBlank()) {
            throw new ExternalServiceException("OpenRouter hat keinen Text geliefert (finish_reason: "
                    + choice.path("finish_reason") + ")");
        }
        log.info("Antwort von {}", response.path("model").asString());
        return extractJson(content.asString());
    }

    private static JsonNode strictSchema(JsonNode schema) {
        ObjectNode copy = (ObjectNode) schema.deepCopy();
        copy.put("additionalProperties", false);
        for (JsonNode property : copy.path("properties")) {
            ((ObjectNode) property).remove(UNSUPPORTED_KEYWORDS);
        }
        return copy;
    }

    /** Modelle ohne strukturierte Ausgabe packen das JSON gern in einen Markdown-Block. */
    private static String extractJson(String text) {
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        return start >= 0 && end > start ? text.substring(start, end + 1) : text;
    }
}
