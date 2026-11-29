package bg.tuvarna.mechtech.ai;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Настройки на AI асистента. Работи с всеки OpenAI-съвместим сървър:
 * - локално: Ollama (http://localhost:11434/v1), без ключ
 * - онлайн: Groq (https://api.groq.com/openai/v1), с безплатен ключ
 *
 * @param enabled        дали да се вика езиковият модел (иначе само резервния режим)
 * @param baseUrl        адрес на OpenAI-съвместимото API
 * @param apiKey         ключ (празен за Ollama)
 * @param model          име на модела, напр. llama3.1:8b или llama-3.1-8b-instant
 * @param timeoutSeconds след колко секунди да се откаже и да мине на резервния режим
 */
@ConfigurationProperties(prefix = "app.ai")
public record AiProperties(boolean enabled, String baseUrl, String apiKey, String model, int timeoutSeconds) {

    public boolean hasApiKey() {
        return apiKey != null && !apiKey.isBlank();
    }
}
