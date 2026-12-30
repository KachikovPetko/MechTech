package bg.tuvarna.mechtech.ai;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Настройки на Python услугата с обучения модел (папка ai-service).
 *
 * @param enabled       дали да се вика
 * @param baseUrl       адрес на услугата
 * @param timeoutMs     общо време за цялата заявка - свързване, чакане и четене на отговора
 * @param minConfidence при каква увереност моделът има предимство пред езиковия модел
 */
@ConfigurationProperties(prefix = "app.ai.classifier")
public record ClassifierProperties(@DefaultValue("true") boolean enabled,
                                   @DefaultValue("http://localhost:8000") String baseUrl,
                                   @DefaultValue("1500") int timeoutMs,
                                   @DefaultValue("0.5") double minConfidence) {
}
