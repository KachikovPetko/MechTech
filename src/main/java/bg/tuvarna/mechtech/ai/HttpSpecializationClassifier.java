package bg.tuvarna.mechtech.ai;

import bg.tuvarna.mechtech.config.RequestIdFilter;
import bg.tuvarna.mechtech.model.enums.Specialization;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.micrometer.core.instrument.MeterRegistry;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.ThreadContext;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Адаптер към Python услугата с обучения модел (POST /suggest).
 * Лимитът е за цялата заявка, затова и сървър, който праща отговора на части, не може да ни задържи.
 * Няма повторен опит: при отказ асистентът продължава без класификатора.
 */
@Component
public class HttpSpecializationClassifier implements SpecializationClassifier {

    private static final Logger log = LogManager.getLogger(HttpSpecializationClassifier.class);
    static final String METRIC = "mechtech.classifier.requests";

    private final ClassifierProperties props;
    private final ObjectMapper mapper;
    private final MeterRegistry metrics;
    private final HttpClient client;

    public HttpSpecializationClassifier(ClassifierProperties props, ObjectMapper mapper, MeterRegistry metrics) {
        this.props = props;
        this.mapper = mapper;
        this.metrics = metrics;
        this.client = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofMillis(props.timeoutMs()))
                .build();
    }

    @Override
    public SpecializationPrediction classify(String problemDescription) {
        if (!props.enabled()) {
            return SpecializationPrediction.unavailable();
        }
        long start = System.nanoTime();
        SpecializationPrediction prediction = SpecializationPrediction.unavailable();
        String outcome;
        CompletableFuture<HttpResponse<String>> call = null;
        try {
            call = client.sendAsync(request(problemDescription), HttpResponse.BodyHandlers.ofString());
            HttpResponse<String> response = call.get(props.timeoutMs(), TimeUnit.MILLISECONDS);
            if (response.statusCode() == 200) {
                prediction = parse(response.body());
                outcome = "success";
            } else {
                outcome = response.statusCode() == 503 ? "unavailable" : "invalid_response";
            }
        } catch (TimeoutException ex) {
            call.cancel(true);
            outcome = "timeout";
        } catch (ExecutionException ex) {
            outcome = ex.getCause() instanceof java.net.http.HttpTimeoutException ? "timeout" : "unavailable";
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            outcome = "unavailable";
        } catch (RuntimeException ex) {
            outcome = "invalid_response";
        }

        long nanos = System.nanoTime() - start;
        metrics.timer(METRIC, "outcome", outcome).record(nanos, TimeUnit.NANOSECONDS);
        // без текста на клиента в лога
        log.info("event=classifier outcome={} ms={} modelVersion={}", outcome, nanos / 1_000_000, prediction.modelVersion());
        return prediction;
    }

    private HttpRequest request(String problemDescription) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(props.baseUrl() + "/suggest"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(
                        mapper.writeValueAsString(Map.of("description", problemDescription))));
        String requestId = ThreadContext.get(RequestIdFilter.KEY);
        if (requestId != null) {
            builder.header(RequestIdFilter.HEADER, requestId);
        }
        return builder.build();
    }

    private SpecializationPrediction parse(String body) {
        Answer answer = mapper.readValue(body, Answer.class);
        if (answer.modelVersion() == null || answer.modelVersion().isBlank()) {
            throw new IllegalStateException("Липсва версия на модела");
        }
        if (answer.confidence() == null || !(answer.confidence() >= 0 && answer.confidence() <= 1)) {
            throw new IllegalStateException("Невалидна увереност");
        }
        return new SpecializationPrediction(Specialization.valueOf(answer.specialization()),
                answer.confidence(), answer.modelVersion());
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Answer(String specialization, Double confidence, String modelVersion) {
    }
}
