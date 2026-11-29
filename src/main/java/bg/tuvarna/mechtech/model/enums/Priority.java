package bg.tuvarna.mechtech.model.enums;

/**
 * Приоритет на поръчката. daysToComplete е срокът по подразбиране,
 * след който поръчката се смята за просрочена.
 */
public enum Priority {
    LOW("Нисък", 10),
    NORMAL("Нормален", 5),
    HIGH("Висок", 2),
    URGENT("Спешен", 1);

    private final String label;
    private final int daysToComplete;

    Priority(String label, int daysToComplete) {
        this.label = label;
        this.daysToComplete = daysToComplete;
    }

    public String getLabel() {
        return label;
    }

    public int getDaysToComplete() {
        return daysToComplete;
    }
}
