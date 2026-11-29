package bg.tuvarna.mechtech.model.enums;

public enum Specialization {
    ENGINE("Двигател"),
    TRANSMISSION("Скоростна кутия и трансмисия"),
    ELECTRICAL("Електрика и електроника"),
    BRAKES("Спирачна система"),
    SUSPENSION("Окачване и ходова част"),
    AIR_CONDITIONING("Климатик и отопление"),
    BODYWORK("Каросерия"),
    GENERAL("Общ ремонт и обслужване");

    private final String label;

    Specialization(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
