package at.htl.sidequest.external;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/** Waehlt das LLM: mit OpenRouter-API-Key ueber OpenRouter, sonst lokal ueber Ollama. */
@Configuration
public class LlmConfig {

    private static final Logger log = LoggerFactory.getLogger(LlmConfig.class);

    @Bean
    LlmClient llmClient(@Value("${sidequest.openrouter.api-key:}") String openRouterKey,
                        @Value("${sidequest.openrouter.models:}") List<String> openRouterModels,
                        @Value("${sidequest.openrouter.base-url:https://openrouter.ai/api/v1}") String openRouterUrl,
                        @Value("${sidequest.ollama.base-url}") String ollamaUrl,
                        @Value("${sidequest.ollama.model}") String ollamaModel,
                        @Value("${sidequest.user-agent}") String userAgent) {
        if (openRouterKey.isBlank()) {
            log.info("LLM: Ollama, Modell {}", ollamaModel);
            return new OllamaClient(ollamaUrl, ollamaModel, userAgent);
        }
        List<String> models = openRouterModels.stream().map(String::strip).filter(m -> !m.isEmpty()).toList();
        if (models.isEmpty()) {
            throw new IllegalStateException("OPENROUTER_API_KEY ist gesetzt, aber es fehlt die Modell-ID: "
                    + "sidequest.openrouter.models in application.properties eintragen.");
        }
        log.info("LLM: OpenRouter, Modelle {}", models);
        return new OpenRouterClient(openRouterUrl, openRouterKey.strip(), models, userAgent);
    }
}
