package bg.tuvarna.mechtech.ai;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Минимален клиент към OpenAI-съвместимо /chat/completions API.
 * Така един и същи код работи и с Ollama (локално), и с Groq (онлайн).
 */
@Component
public class LlmClient {

    private final AiProperties props;
    private final RestClient restClient;
    private final ObjectMapper mapper;

    public LlmClient(AiProperties props, ObjectMapper mapper) {
        this.props = props;
        this.mapper = mapper;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(Math.max(5, props.timeoutSeconds())));
        RestClient.Builder b = RestClient.builder()
                .baseUrl(props.baseUrl())
                .requestFactory(factory)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE);
        if (props.hasApiKey()) {
            b.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + props.apiKey());
        }
        this.restClient = b.build();
    }

    /** Праща системно + потребителско съобщение и връща текста на отговора. */
    public String chat(String systemPrompt, String userPrompt) {
        ChatRequest request = new ChatRequest(
                props.model(),
                List.of(new Message("system", systemPrompt), new Message("user", userPrompt)),
                0.1,
                Map.of("type", "json_object"));
        // четем като текст и парсваме сами - някои сървъри не връщат правилен Content-Type
        String raw = restClient.post()
                .uri("/chat/completions")
                .body(mapper.writeValueAsString(request))
                .retrieve()
                .body(String.class);
        ChatResponse response = mapper.readValue(raw, ChatResponse.class);
        if (response == null || response.choices() == null || response.choices().isEmpty()) {
            throw new IllegalStateException("Празен отговор от модела: " + raw);
        }
        return response.choices().getFirst().message().content();
    }

    public String modelName() {
        return props.model();
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record ChatRequest(String model, List<Message> messages, double temperature,
                       @JsonProperty("response_format") Map<String, String> responseFormat) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Message(String role, String content) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ChatResponse(List<Choice> choices) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Choice(Message message) {
    }
}
