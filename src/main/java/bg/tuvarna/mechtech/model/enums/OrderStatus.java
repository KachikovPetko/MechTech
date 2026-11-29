package bg.tuvarna.mechtech.model.enums;

import java.util.EnumSet;
import java.util.Set;

public enum OrderStatus {
    NEW("Нова"),
    ASSIGNED("Разпределена"),
    IN_PROGRESS("В ремонт"),
    WAITING_PARTS("Чака части"),
    COMPLETED("Готова за получаване"),
    DELIVERED("Предадена на клиента"),
    CANCELLED("Отказана");

    private final String label;

    OrderStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** Статуси, при които поръчката още се работи и натоварва механика. */
    public static Set<OrderStatus> active() {
        return EnumSet.of(ASSIGNED, IN_PROGRESS, WAITING_PARTS);
    }

    /** Статуси, при които поръчката е приключила. */
    public boolean isFinal() {
        return this == COMPLETED || this == DELIVERED || this == CANCELLED;
    }

    /** Позволени преходи между статусите. */
    public boolean canMoveTo(OrderStatus next) {
        return switch (this) {
            case NEW -> next == ASSIGNED || next == CANCELLED;
            case ASSIGNED -> next == IN_PROGRESS || next == NEW || next == CANCELLED;
            case IN_PROGRESS -> next == WAITING_PARTS || next == COMPLETED || next == CANCELLED;
            case WAITING_PARTS -> next == IN_PROGRESS || next == CANCELLED;
            case COMPLETED -> next == DELIVERED || next == IN_PROGRESS;
            case DELIVERED, CANCELLED -> false;
        };
    }
}
