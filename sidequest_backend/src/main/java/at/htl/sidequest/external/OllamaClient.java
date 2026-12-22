package at.htl.sidequest.external;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.time.Duration;
import java.util.List;

/** LLM lokal ueber Ollama (POST /api/chat mit strukturierter JSON-Ausgabe). */
@Component
public class OllamaClient implements LlmClient {

    private final String baseUrl;
    private final String model;
    private final String userAgent;

    public OllamaClient(@Value("${sidequest.ollama.base-url}") String baseUrl,
                        @Value("${sidequest.ollama.model}") String model,
                        @Value("${sidequest.user-agent}") String userAgent) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.model = model;
        this.userAgent = userAgent;
    }

    @Override
    public String chat(List<ChatMessage> messages, JsonNode jsonSchema, Duration timeout) {
        ObjectNode request = Http.JSON.createObjectNode();
        request.put("model", model);
        request.put("stream", false);
        request.set("format", jsonSchema);
        // Modell im Speicher halten, damit nicht jede Quest neu geladen werden muss
        request.put("keep_alive", "30m");
        // num_predict begrenzt die Antwortlaenge, falls das Modell abschweift
        request.putObject("options").put("temperature", 0.8).put("num_predict", 400);
        ArrayNode list = request.putArray("messages");
        for (ChatMessage message : messages) {
            list.addObject().put("role", message.role()).put("content", message.content());
        }
        try {
            String response = Http.client(userAgent, timeout).post()
                    .uri(baseUrl + "/api/chat")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Http.JSON.writeValueAsString(request))
                    .retrieve()
                    .body(String.class);
            return Http.JSON.readTree(response).path("message").path("content").asString();
        } catch (RuntimeException e) {
            throw new ExternalServiceException("Ollama nicht erreichbar oder zu langsam: " + e.getMessage(), e);
        }
    }
}
