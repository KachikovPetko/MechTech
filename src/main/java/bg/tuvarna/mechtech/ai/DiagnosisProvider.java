package bg.tuvarna.mechtech.ai;

import bg.tuvarna.mechtech.model.Part;

import java.util.List;

/**
 * Източник на предложения за диагностика (Strategy).
 * Има две реализации - с езиков модел (Llama) и резервна по ключови думи.
 */
public interface DiagnosisProvider {

    DiagnosisSuggestion suggest(DiagnosisRequest request, List<Part> catalog);
}
