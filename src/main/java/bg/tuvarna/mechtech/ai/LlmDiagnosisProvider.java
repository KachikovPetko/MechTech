package bg.tuvarna.mechtech.ai;

import bg.tuvarna.mechtech.model.Part;
import bg.tuvarna.mechtech.model.enums.Priority;
import bg.tuvarna.mechtech.model.enums.Specialization;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Предложение за диагностика от езиков модел (Llama 3.1 през Ollama или Groq).
 * Моделът получава описанието, данните за колата и списък с частите в склада
 * и връща JSON, който се валидира и превръща в DiagnosisSuggestion.
 */
@Component
public class LlmDiagnosisProvider implements DiagnosisProvider {

    static final String SYSTEM_PROMPT = """
            Ти си опитен автомеханик-диагностик в автосервиз в България.
            По описанието на проблема от клиента и данните за автомобила предложи 2-3 вероятни технически причини.
            Отговаряй САМО с един валиден JSON обект, без друг текст, със следните полета:
            {
              "causes": ["най-вероятна причина", "втора причина", "трета причина"],
              "specialization": "код на специализацията",
              "priority": "LOW | NORMAL | HIGH | URGENT",
              "estimated_hours": число - очакван труд в часове,
              "parts": ["каталожен номер от списъка или кратко общо име на част"],
              "advice": "едно-две изречения съвет към механика"
            }
            Кодове на специализациите (избери точно един):
            %s
            Правила:
            - Пиши причините и съвета на правилен български език, кратко и конкретно.
            - Климатик и отопление са AIR_CONDITIONING, не ELECTRICAL.
            - URGENT е само ако колата е опасна за каране или не тръгва (спирачки, не пали, дим, прегряване).
            - HIGH - ако проблемът ще се влоши бързо; LOW - планово обслужване.
            - За parts: ако нужната част е в списъка със складови части - напиши ТОЧНО каталожния ѝ номер.
              Ако я няма - напиши само кратко общо име на български (напр. "акумулатор"),
              без марка и без измислени каталожни номера.
            - Не измисляй факти за автомобила, които не са дадени.
            """.formatted(Arrays.stream(Specialization.values())
            .map(s -> "- " + s.name() + " (" + s.getLabel() + ")")
            .collect(Collectors.joining("\n")));

    private final LlmClient client;
    private final ObjectMapper mapper;

    public LlmDiagnosisProvider(LlmClient client, ObjectMapper mapper) {
        this.client = client;
        this.mapper = mapper;
    }

    @Override
    public DiagnosisSuggestion suggest(DiagnosisRequest request, List<Part> catalog) {
        return ask(buildUserPrompt(request, catalog), catalog);
    }

    /** Специализацията е от обучения модел - причините и частите трябва да са за нея, а не за друга система. */
    public DiagnosisSuggestion suggest(DiagnosisRequest request, List<Part> catalog, SpecializationPrediction prediction) {
        Specialization s = prediction.specialization();
        String prompt = buildUserPrompt(request, catalog)
                + "\n\nСпециализацията вече е определена: " + s.name() + " (" + s.getLabel() + ")."
                + " Предложи причини, части и съвет само за тази система на автомобила.";
        return ask(prompt, catalog).withPrediction(prediction);
    }

    private DiagnosisSuggestion ask(String userPrompt, List<Part> catalog) {
        long start = System.currentTimeMillis();
        String content = client.chat(SYSTEM_PROMPT, userPrompt);
        LlmAnswer answer = parse(content);

        List<String> causes = answer.causes() == null ? List.of() : answer.causes().stream()
                .filter(c -> c != null && !c.isBlank()).limit(5).toList();
        if (causes.isEmpty()) {
            throw new IllegalStateException("Моделът не върна причини");
        }
        return new DiagnosisSuggestion(
                causes,
                parseEnum(Specialization.class, answer.specialization(), Specialization.GENERAL),
                parseEnum(Priority.class, answer.priority(), Priority.NORMAL),
                sanitizeHours(answer.estimatedHours()),
                PartMatcher.match(answer.parts() == null ? List.of() : answer.parts(), catalog),
                answer.advice(),
                "llm",
                client.modelName(),
                System.currentTimeMillis() - start);
    }

    String buildUserPrompt(DiagnosisRequest request, List<Part> catalog) {
        String parts = catalog.stream()
                .limit(80)
                .map(p -> p.getPartNumber() + " - " + p.getName())
                .collect(Collectors.joining("\n"));
        return "Автомобил: " + request.carSummary() + "\n"
                + "Описание на проблема от клиента: " + request.problemDescription() + "\n\n"
                + "Части в склада (каталожен номер - име):\n" + (parts.isBlank() ? "(няма)" : parts);
    }

    /** Взима JSON обекта от отговора, дори моделът да е добавил текст или ``` около него. */
    LlmAnswer parse(String content) {
        if (content == null) throw new IllegalStateException("Празен отговор");
        int from = content.indexOf('{');
        int to = content.lastIndexOf('}');
        if (from < 0 || to <= from) {
            throw new IllegalStateException("В отговора няма JSON: " + content);
        }
        return mapper.readValue(content.substring(from, to + 1), LlmAnswer.class);
    }

    private static <E extends Enum<E>> E parseEnum(Class<E> type, String value, E fallback) {
        if (value == null) return fallback;
        try {
            return Enum.valueOf(type, value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return fallback;
        }
    }

    private static BigDecimal sanitizeHours(BigDecimal hours) {
        if (hours == null || hours.signum() <= 0) return null;
        return hours.min(BigDecimal.valueOf(40));
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record LlmAnswer(List<String> causes,
                     String specialization,
                     String priority,
                     @JsonProperty("estimated_hours") BigDecimal estimatedHours,
                     List<String> parts,
                     String advice) {
    }
}
