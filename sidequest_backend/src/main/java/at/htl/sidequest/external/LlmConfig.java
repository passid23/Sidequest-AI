package at.htl.sidequest.external;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.stream.Stream;

/** Waehlt das LLM: mit OpenRouter-API-Key ueber OpenRouter, sonst lokal ueber Ollama. */
@Configuration
public class LlmConfig {

    private static final Logger log = LoggerFactory.getLogger(LlmConfig.class);

    @Bean
    LlmClient llmClient(@Value("${sidequest.openrouter.api-key:}") String openRouterKey,
                        @Value("${sidequest.openrouter.model:}") String openRouterModel,
                        @Value("${sidequest.openrouter.fallback-model:}") String openRouterFallback,
                        @Value("${sidequest.openrouter.base-url:https://openrouter.ai/api/v1}") String openRouterUrl,
                        @Value("${sidequest.ollama.base-url}") String ollamaUrl,
                        @Value("${sidequest.ollama.model}") String ollamaModel,
                        @Value("${sidequest.user-agent}") String userAgent) {
        if (openRouterKey.isBlank()) {
            log.info("LLM: Ollama, Modell {}", ollamaModel);
            return new OllamaClient(ollamaUrl, ollamaModel, userAgent);
        }
        if (openRouterModel.isBlank()) {
            throw new IllegalStateException("OPENROUTER_API_KEY ist gesetzt, aber es fehlt die Modell-ID: "
                    + "sidequest.openrouter.model in application.properties eintragen.");
        }
        List<String> models = Stream.of(openRouterModel, openRouterFallback)
                .map(String::strip).filter(m -> !m.isEmpty()).toList();
        log.info("LLM: OpenRouter, Modelle {}", models);
        return new OpenRouterClient(openRouterUrl, openRouterKey.strip(), models, userAgent);
    }
}
