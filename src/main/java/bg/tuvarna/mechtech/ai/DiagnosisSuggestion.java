package bg.tuvarna.mechtech.ai;

import bg.tuvarna.mechtech.model.enums.Priority;
import bg.tuvarna.mechtech.model.enums.Specialization;

import java.math.BigDecimal;
import java.util.List;

/**
 * Предложение на асистента.
 *
 * @param causes          вероятни причини, подредени по вероятност
 * @param specialization  каква специализация трябва на механика
 * @param priority        предложен приоритет
 * @param estimatedHours  очакван труд в часове
 * @param parts           части, които вероятно ще трябват (свързани със склада, ако ги има)
 * @param advice          кратък съвет към механика/рецепцията
 * @param source          "llm" или "fallback"
 * @param modelName       кой модел е отговорил
 * @param durationMs      за колко време
 * @param specializationSource кой е определил специализацията: "classifier" (обученият модел), "llm" или "rules"
 * @param classifierVersion    версия на обучения модел, ако той е определил специализацията
 * @param confidence           увереност на обучения модел (0-1)
 */
public record DiagnosisSuggestion(List<String> causes,
                                  Specialization specialization,
                                  Priority priority,
                                  BigDecimal estimatedHours,
                                  List<SuggestedPart> parts,
                                  String advice,
                                  String source,
                                  String modelName,
                                  long durationMs,
                                  String specializationSource,
                                  String classifierVersion,
                                  Double confidence) {

    /** Предложение, при което специализацията е от самия източник, а не от обучения модел. */
    public DiagnosisSuggestion(List<String> causes, Specialization specialization, Priority priority,
                               BigDecimal estimatedHours, List<SuggestedPart> parts, String advice,
                               String source, String modelName, long durationMs) {
        this(causes, specialization, priority, estimatedHours, parts, advice, source, modelName, durationMs,
                "llm".equals(source) ? "llm" : "rules", null, null);
    }

    /** Същото предложение, но със специализация от обучения модел. */
    public DiagnosisSuggestion withPrediction(SpecializationPrediction p) {
        return new DiagnosisSuggestion(causes, p.specialization(), priority, estimatedHours, parts, advice,
                source, modelName, durationMs, "classifier", p.modelVersion(), p.confidence());
    }

    public record SuggestedPart(String name, Long partId, String partNumber, Integer inStock) {
        public boolean inCatalog() {
            return partId != null;
        }
    }

    public boolean fromLlm() {
        return "llm".equals(source);
    }

    /** Четим текст - записва се към поръчката. */
    public String toText() {
        StringBuilder sb = new StringBuilder();
        sb.append("Вероятни причини:\n");
        causes.forEach(c -> sb.append("- ").append(c).append('\n'));
        sb.append("Специализация: ").append(specialization.getLabel());
        if (classifierVersion != null) {
            sb.append(" (обучен модел ").append(classifierVersion)
                    .append(", увереност ").append(Math.round(confidence * 100)).append("%)");
        }
        sb.append('\n');
        sb.append("Приоритет: ").append(priority.getLabel()).append('\n');
        if (estimatedHours != null) {
            sb.append("Очакван труд: ").append(estimatedHours.stripTrailingZeros().toPlainString()).append(" ч\n");
        }
        if (!parts.isEmpty()) {
            sb.append("Вероятно нужни части:\n");
            parts.forEach(p -> {
                sb.append("- ").append(p.name());
                if (p.inCatalog()) {
                    sb.append(" [").append(p.partNumber()).append(", налични: ").append(p.inStock()).append("]");
                } else {
                    sb.append(" [няма в склада]");
                }
                sb.append('\n');
            });
        }
        if (advice != null && !advice.isBlank()) {
            sb.append("Съвет: ").append(advice).append('\n');
        }
        sb.append("(").append(fromLlm() ? modelName : "резервен режим по ключови думи")
                .append(", ").append(durationMs).append(" ms)");
        return sb.toString();
    }
}
