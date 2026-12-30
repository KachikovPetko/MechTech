package bg.tuvarna.mechtech.ai;

import bg.tuvarna.mechtech.model.Part;
import bg.tuvarna.mechtech.model.enums.Priority;
import bg.tuvarna.mechtech.model.enums.Specialization;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.*;

/**
 * Резервен режим - когато езиковият модел не е достъпен.
 * Класифицира описанието по ключови думи (на български и английски).
 */
@Component
public class KeywordDiagnosisProvider implements DiagnosisProvider {

    private record Rule(Specialization specialization, List<String> keywords, List<String> causes,
                        List<String> parts, BigDecimal hours) {
    }

    private static final List<Rule> RULES = List.of(
            new Rule(Specialization.BRAKES,
                    List.of("спир", "накладк", "диск", "скърц", "апарат", "ръчна", "brake", "pad"),
                    List.of("Износени спирачни накладки", "Изкривени или износени спирачни дискове",
                            "Заседнал спирачен апарат"),
                    List.of("спирачни накладки", "спирачни дискове"), new BigDecimal("1.5")),
            new Rule(Specialization.ENGINE,
                    List.of("двигат", "мотор", "чука", "дими", "мощност", "масло", "прегр", "check", "свещ",
                            "тресе", "engine", "smoke", "oil"),
                    List.of("Проблем в запалването (свещи, бобини)", "Теч или изгаряне на масло",
                            "Проблем в горивната система (дюзи, помпа)"),
                    List.of("запалителни свещи", "маслен филтър", "двигателно масло"), new BigDecimal("2.5")),
            new Rule(Specialization.TRANSMISSION,
                    List.of("скорост", "съединит", "кутия", "предавк", "превключ", "clutch", "gear", "transmission"),
                    List.of("Износен съединител", "Износени синхронизатори", "Ниско ниво на трансмисионно масло"),
                    List.of("комплект съединител", "трансмисионно масло"), new BigDecimal("4")),
            new Rule(Specialization.ELECTRICAL,
                    List.of("акумулат", "не пали", "ток", "светлин", "лампа", "крушка", "табло", "сензор",
                            "генерат", "алтернат", "battery", "alternator", "electric"),
                    List.of("Изтощен или повреден акумулатор", "Неизправен алтернатор", "Окислени контакти или прекъснат кабел"),
                    List.of("акумулатор", "крушка"), new BigDecimal("1")),
            new Rule(Specialization.SUSPENSION,
                    List.of("окачв", "амортис", "трака", "неравност", "кормил", "носач", "шарнир", "тампон",
                            "дърпа", "suspension", "shock"),
                    List.of("Износени амортисьори", "Износен шарнир или тампони на носача", "Разстроен ъгъл на колелата"),
                    List.of("амортисьор", "шарнир"), new BigDecimal("2")),
            new Rule(Specialization.AIR_CONDITIONING,
                    List.of("климат", "студено", "отоплен", "парно", "фреон", "вентилат", "a/c", "aircon"),
                    List.of("Липса на фреон (теч в системата)", "Неизправен компресор на климатика",
                            "Запушен филтър на купето"),
                    List.of("филтър купе", "фреон"), new BigDecimal("1.5")),
            new Rule(Specialization.BODYWORK,
                    List.of("каросер", "удар", "вдлъбн", "драскот", "ръжда", "броня", "калник", "врата", "body"),
                    List.of("Механична повреда по каросерията", "Корозия"),
                    List.of(), new BigDecimal("3"))
    );

    private static final List<String> URGENT = List.of("не пали", "не спира", "дими", "прегрява", "пожар",
            "теч на спирачна", "не тръгва");
    private static final List<String> HIGH = List.of("чука", "скърца силно", "лампа свети", "check engine", "вибрира", "тресе");
    private static final List<String> LOW = List.of("обслужване", "смяна на масло", "преглед", "годишен");

    @Override
    public DiagnosisSuggestion suggest(DiagnosisRequest request, List<Part> catalog) {
        return build(request, catalog, bestRule(textOf(request)));
    }

    /** Когато специализацията вече е известна от обучения модел - причините и частите са за нея. */
    public DiagnosisSuggestion suggest(DiagnosisRequest request, List<Part> catalog, SpecializationPrediction prediction) {
        Rule rule = RULES.stream()
                .filter(r -> r.specialization() == prediction.specialization())
                .findFirst().orElse(null);
        return build(request, catalog, rule).withPrediction(prediction);
    }

    private static String textOf(DiagnosisRequest request) {
        return request.problemDescription() == null ? "" : request.problemDescription().toLowerCase(Locale.ROOT);
    }

    private static Rule bestRule(String text) {
        Rule best = null;
        int bestScore = 0;
        for (Rule rule : RULES) {
            int score = (int) rule.keywords().stream().filter(text::contains).count();
            if (score > bestScore) {
                bestScore = score;
                best = rule;
            }
        }
        return best;
    }

    private DiagnosisSuggestion build(DiagnosisRequest request, List<Part> catalog, Rule best) {
        long start = System.currentTimeMillis();
        String text = textOf(request);
        List<String> causes;
        Specialization specialization;
        List<String> parts;
        BigDecimal hours;
        if (best == null) {
            specialization = Specialization.GENERAL;
            causes = List.of("Описанието не е достатъчно конкретно - нужна е компютърна диагностика и общ преглед");
            parts = List.of();
            hours = BigDecimal.ONE;
        } else {
            specialization = best.specialization();
            causes = best.causes();
            parts = best.parts();
            hours = best.hours();
        }

        return new DiagnosisSuggestion(causes, specialization, priorityFor(text), hours,
                PartMatcher.match(parts, catalog),
                "Причините са типични за тази специализация - провери с реален преглед.",
                "fallback", "keywords", System.currentTimeMillis() - start);
    }

    static Priority priorityFor(String text) {
        if (URGENT.stream().anyMatch(text::contains)) return Priority.URGENT;
        if (HIGH.stream().anyMatch(text::contains)) return Priority.HIGH;
        if (LOW.stream().anyMatch(text::contains)) return Priority.LOW;
        return Priority.NORMAL;
    }
}
