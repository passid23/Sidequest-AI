package at.htl.sidequest.external;

import tools.jackson.databind.JsonNode;

import java.time.Duration;
import java.util.List;

public interface LlmClient {

    record ChatMessage(String role, String content) {
    }

    /**
     * Schickt den Chat an das LLM und liefert den Antworttext.
     *
     * @param jsonSchema JSON-Schema, dem die Antwort entsprechen soll
     * @throws ExternalServiceException bei Timeout oder wenn das LLM nicht erreichbar ist
     */
    String chat(List<ChatMessage> messages, JsonNode jsonSchema, Duration timeout);
}
