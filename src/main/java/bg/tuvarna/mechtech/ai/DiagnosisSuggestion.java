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
 */
public record DiagnosisSuggestion(List<String> causes,
                                  Specialization specialization,
                                  Priority priority,
                                  BigDecimal estimatedHours,
                                  List<SuggestedPart> parts,
                                  String advice,
                                  String source,
                                  String modelName,
                                  long durationMs) {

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
        sb.append("Специализация: ").append(specialization.getLabel()).append('\n');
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
