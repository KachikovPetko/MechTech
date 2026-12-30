package bg.tuvarna.mechtech.ai;

import bg.tuvarna.mechtech.model.enums.Specialization;

/**
 * Отговор на класификатора. При отказ специализацията и версията са null -
 * не се измисля стойност, която да изглежда като отговор от модела.
 */
public record SpecializationPrediction(Specialization specialization, double confidence, String modelVersion) {

    private static final SpecializationPrediction UNAVAILABLE = new SpecializationPrediction(null, 0, null);

    public static SpecializationPrediction unavailable() {
        return UNAVAILABLE;
    }

    public boolean available() {
        return specialization != null;
    }
}
