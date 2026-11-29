package bg.tuvarna.mechtech.ai;

import bg.tuvarna.mechtech.ai.DiagnosisSuggestion.SuggestedPart;
import bg.tuvarna.mechtech.model.Part;

import java.util.*;

/**
 * Свързва имената на части от предложението с реалните части в склада:
 * първо по каталожен номер, после по общи думи в наименованието.
 */
final class PartMatcher {

    private PartMatcher() {
    }

    static List<SuggestedPart> match(List<String> suggested, List<Part> catalog) {
        List<SuggestedPart> result = new ArrayList<>();
        Set<Long> used = new HashSet<>();
        for (String raw : suggested) {
            if (raw == null || raw.isBlank()) continue;
            String name = raw.trim();
            Optional<Part> found = byNumber(name, catalog).or(() -> byWords(name, catalog));
            if (found.isPresent() && used.add(found.get().getId())) {
                Part p = found.get();
                result.add(new SuggestedPart(p.getName(), p.getId(), p.getPartNumber(), p.getQuantityInStock()));
            } else if (found.isEmpty()) {
                result.add(new SuggestedPart(stripInventedCode(name), null, null, null));
            }
        }
        return result;
    }

    /** Моделът понякога измисля каталожни номера ("TO-1234 - Синхронизатор") - махаме ги, щом частта я няма. */
    static String stripInventedCode(String name) {
        String cleaned = name.replaceFirst("^[\\p{Lu}0-9][\\p{Lu}0-9 ._/-]*\\d[\\p{Lu}0-9 ._/-]*\\s+-\\s+", "").trim();
        return cleaned.isEmpty() ? name : cleaned;
    }

    private static Optional<Part> byNumber(String text, List<Part> catalog) {
        String upper = text.toUpperCase(Locale.ROOT);
        return catalog.stream().filter(p -> upper.contains(p.getPartNumber().toUpperCase(Locale.ROOT))).findFirst();
    }

    private static Optional<Part> byWords(String text, List<Part> catalog) {
        Set<String> words = significantWords(text);
        if (words.isEmpty()) return Optional.empty();
        Part best = null;
        int bestScore = 0;
        for (Part p : catalog) {
            Set<String> partWords = significantWords(p.getName());
            int score = 0;
            for (String w : words) {
                for (String pw : partWords) {
                    // сравняваме по корен - първите 5 букви ("накладки" ~ "накладка")
                    if (stem(w).equals(stem(pw))) score++;
                }
            }
            if (score > bestScore) {
                bestScore = score;
                best = p;
            }
        }
        return Optional.ofNullable(best);
    }

    private static Set<String> significantWords(String text) {
        Set<String> words = new HashSet<>();
        for (String w : text.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+")) {
            if (w.length() >= 4) words.add(w);
        }
        return words;
    }

    private static String stem(String word) {
        return word.length() > 5 ? word.substring(0, 5) : word;
    }
}
