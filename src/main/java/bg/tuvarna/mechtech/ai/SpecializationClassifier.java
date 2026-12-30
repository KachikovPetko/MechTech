package bg.tuvarna.mechtech.ai;

/** Определя нужната специализация по описанието на проблема. Не записва нищо и не хвърля грешка при отказ. */
public interface SpecializationClassifier {

    SpecializationPrediction classify(String problemDescription);
}
