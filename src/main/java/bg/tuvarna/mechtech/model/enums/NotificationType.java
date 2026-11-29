package bg.tuvarna.mechtech.model.enums;

public enum NotificationType {
    ORDER_COMPLETED("Готов автомобил"),
    LOW_STOCK("Недостатъчна наличност"),
    ORDER_OVERDUE("Просрочена поръчка"),
    ORDER_ASSIGNED("Нова поръчка към механик");

    private final String label;

    NotificationType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
