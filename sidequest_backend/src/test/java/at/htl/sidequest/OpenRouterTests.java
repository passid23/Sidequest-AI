package at.htl.sidequest;

import at.htl.sidequest.external.ExternalServiceException;
import at.htl.sidequest.external.Http;
import at.htl.sidequest.external.LlmClient;
import at.htl.sidequest.external.LlmClient.ChatMessage;
import at.htl.sidequest.external.LlmConfig;
import at.htl.sidequest.external.OllamaClient;
import at.htl.sidequest.external.OpenRouterClient;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import tools.jackson.databind.JsonNode;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OpenRouterTests {

    private static final JsonNode SCHEMA = Http.JSON.readTree("""
            {"type": "object", "properties": {"title": {"type": "string", "minLength": 3}}, "required": ["title"]}""");

    private final ApplicationContextRunner context = new ApplicationContextRunner()
            .withUserConfiguration(LlmConfig.class)
            .withPropertyValues("sidequest.ollama.base-url=http://localhost:1", "sidequest.ollama.model=test",
                    "sidequest.user-agent=Test");

    private HttpServer server;
    private int status = 200;
    private String response;
    private String path;
    private String authorization;
    private JsonNode request;

    @BeforeEach
    void startServer() throws Exception {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", exchange -> {
            path = exchange.getRequestURI().getPath();
            authorization = exchange.getRequestHeaders().getFirst("Authorization");
            request = Http.JSON.readTree(exchange.getRequestBody().readAllBytes());
            byte[] body = response.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    private String chat() {
        String url = "http://" + server.getAddress().getHostString() + ":" + server.getAddress().getPort() + "/api/v1";
        return new OpenRouterClient(url, "test-key", List.of("a/erstes", "b/fallback"), "Test")
                .chat(List.of(new ChatMessage("user", "Hallo")), SCHEMA, Duration.ofSeconds(5));
    }

    @Test
    void sendsKeyModelsAndSchemaAndUnwrapsMarkdown() {
        response = """
                {"choices": [{"message": {"content": "```json\\n{\\"title\\": \\"Test\\"}\\n```"}}]}""";

        assertThat(chat()).isEqualTo("{\"title\": \"Test\"}");
        assertThat(path).isEqualTo("/api/v1/chat/completions");
        assertThat(authorization).isEqualTo("Bearer test-key");
        assertThat(request.path("models")).isEqualTo(Http.JSON.readTree("[\"a/erstes\", \"b/fallback\"]"));
        assertThat(request.path("messages").path(0).path("content").asString()).isEqualTo("Hallo");
        assertThat(request.path("reasoning").path("enabled").asBoolean(true)).isFalse();
        JsonNode sent = request.path("response_format").path("json_schema").path("schema");
        assertThat(sent.path("additionalProperties").isBoolean()).isTrue();
        assertThat(sent.path("properties").path("title").has("minLength")).isFalse();
        assertThat(SCHEMA.path("properties").path("title").has("minLength")).isTrue();
    }

    @Test
    void reportsErrors() {
        response = "{\"error\": {\"code\": 502, \"message\": \"Anbieter down\"}}";
        assertThatThrownBy(this::chat).isInstanceOf(ExternalServiceException.class).hasMessageContaining("Anbieter down");

        response = "{\"choices\": [{\"finish_reason\": \"length\", \"message\": {\"content\": null}}]}";
        assertThatThrownBy(this::chat).isInstanceOf(ExternalServiceException.class).hasMessageContaining("length");

        status = 401;
        response = "{\"error\": {\"message\": \"Key falsch\"}}";
        assertThatThrownBy(this::chat).isInstanceOf(ExternalServiceException.class).hasMessageContaining("401");
    }

    @Test
    void apiKeyDecidesWhichClientIsUsed() {
        context.run(c -> assertThat(c.getBean(LlmClient.class)).isInstanceOf(OllamaClient.class));
        context.withPropertyValues("sidequest.openrouter.api-key=k", "sidequest.openrouter.models=a/b,c/d")
                .run(c -> assertThat(c.getBean(LlmClient.class)).isInstanceOf(OpenRouterClient.class));
        context.withPropertyValues("sidequest.openrouter.api-key=k")
                .run(c -> assertThat(c).getFailure().rootCause().hasMessageContaining("sidequest.openrouter.models"));
    }
}
