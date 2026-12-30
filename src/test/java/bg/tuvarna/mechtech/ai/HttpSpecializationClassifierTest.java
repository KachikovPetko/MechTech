package bg.tuvarna.mechtech.ai;

import bg.tuvarna.mechtech.config.RequestIdFilter;
import bg.tuvarna.mechtech.model.enums.Specialization;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.apache.logging.log4j.ThreadContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

/** Проверява адаптера срещу истински локален HTTP сървър, който се държи добре или зле. */
class HttpSpecializationClassifierTest {

    private static final int TIMEOUT_MS = 400;
    /** допустимо отклонение над лимита при натоварена машина */
    private static final int TOLERANCE_MS = 600;
    private static final String OK = "{\"specialization\":\"BRAKES\",\"confidence\":0.87,\"modelVersion\":\"v1\"}";

    private final SimpleMeterRegistry metrics = new SimpleMeterRegistry();
    private final ExecutorService threads = Executors.newCachedThreadPool();
    private HttpServer server;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.setExecutor(threads);
        server.start();
    }

    @AfterEach
    void stop() {
        ThreadContext.clearAll();
        server.stop(0);
        threads.shutdownNow();
    }

    private HttpSpecializationClassifier classifier(boolean enabled) {
        String url = "http://" + server.getAddress().getHostString() + ":" + server.getAddress().getPort();
        return new HttpSpecializationClassifier(new ClassifierProperties(enabled, url, TIMEOUT_MS, 0.5),
                JsonMapper.builder().build(), metrics);
    }

    private SpecializationPrediction classify(HttpHandler handler) {
        server.createContext("/suggest", handler);
        return classifier(true).classify("Скърцат спирачките");
    }

    private static void respond(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    private long count(String outcome) {
        var timer = metrics.find(HttpSpecializationClassifier.METRIC).tag("outcome", outcome).timer();
        return timer == null ? 0 : timer.count();
    }

    @Test
    void readsPredictionAndSendsTextWithRequestId() {
        AtomicReference<String> body = new AtomicReference<>();
        AtomicReference<String> requestId = new AtomicReference<>();
        ThreadContext.put(RequestIdFilter.KEY, "abc-1");

        SpecializationPrediction p = classify(exchange -> {
            body.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            requestId.set(exchange.getRequestHeaders().getFirst(RequestIdFilter.HEADER));
            respond(exchange, 200, OK);
        });

        assertThat(p).isEqualTo(new SpecializationPrediction(Specialization.BRAKES, 0.87, "v1"));
        assertThat(body.get()).isEqualTo("{\"description\":\"Скърцат спирачките\"}");
        assertThat(requestId.get()).isEqualTo("abc-1");
        assertThat(count("success")).isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "не е json", "", "null", "{}",
            "{\"specialization\":\"PAINT\",\"confidence\":0.9,\"modelVersion\":\"v1\"}",
            "{\"specialization\":\"BRAKES\",\"confidence\":0.9}",
            "{\"specialization\":\"BRAKES\",\"confidence\":0.9,\"modelVersion\":\" \"}",
            "{\"specialization\":\"BRAKES\",\"confidence\":7,\"modelVersion\":\"v1\"}"
    })
    void invalidAnswerIsNotUsed(String body) {
        SpecializationPrediction p = classify(exchange -> respond(exchange, 200, body));

        assertThat(p.available()).isFalse();
        assertThat(p.modelVersion()).isNull();
        assertThat(count("invalid_response")).isEqualTo(1);
    }

    @Test
    void serviceWithoutModelIsUnavailable() {
        assertThat(classify(exchange -> respond(exchange, 503, "{}")).available()).isFalse();
        assertThat(count("unavailable")).isEqualTo(1);
    }

    @Test
    void stoppedServiceIsUnavailable() {
        HttpSpecializationClassifier classifier = classifier(true);
        server.stop(0);

        assertThat(classifier.classify("спирачки").available()).isFalse();
        assertThat(count("unavailable")).isEqualTo(1);
    }

    @Test
    void slowAnswerIsCutAtTheLimit() {
        long start = System.nanoTime();
        SpecializationPrediction p = classify(exchange -> {
            sleep(3000);
            respond(exchange, 200, OK);
        });

        assertThat(p.available()).isFalse();
        assertThat((System.nanoTime() - start) / 1_000_000).isLessThan(TIMEOUT_MS + TOLERANCE_MS);
        assertThat(count("timeout")).isEqualTo(1);
    }

    @Test
    void answerSentInPiecesIsCutAtTheLimit() {
        long start = System.nanoTime();
        SpecializationPrediction p = classify(exchange -> {
            exchange.sendResponseHeaders(200, 0);
            try (OutputStream out = exchange.getResponseBody()) {
                for (byte b : OK.getBytes(StandardCharsets.UTF_8)) {
                    out.write(b);
                    out.flush();
                    sleep(50);
                }
            }
        });

        assertThat(p.available()).isFalse();
        assertThat((System.nanoTime() - start) / 1_000_000).isLessThan(TIMEOUT_MS + TOLERANCE_MS);
        assertThat(count("timeout")).isEqualTo(1);
    }

    @Test
    void disabledClassifierDoesNotCallTheService() {
        server.createContext("/suggest", exchange -> respond(exchange, 200, OK));

        assertThat(classifier(false).classify("спирачки").available()).isFalse();
        assertThat(metrics.find(HttpSpecializationClassifier.METRIC).timer()).isNull();
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }
}
