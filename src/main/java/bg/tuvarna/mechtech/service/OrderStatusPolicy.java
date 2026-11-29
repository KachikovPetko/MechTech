package bg.tuvarna.mechtech.service;

import bg.tuvarna.mechtech.model.enums.OrderStatus;
import bg.tuvarna.mechtech.model.enums.Role;

import java.util.Arrays;
import java.util.List;

/**
 * Кой какъв статус може да слага.
 * - Механикът работи само по своите поръчки: започва, чака части, приключва.
 * - Рецепционистът приема/отказва, предава колата на клиента, връща за доработка.
 * - Администраторът може всички позволени преходи.
 */
public final class OrderStatusPolicy {

    private OrderStatusPolicy() {
    }

    public static boolean canChange(Role role, boolean isAssignedMechanic, OrderStatus from, OrderStatus to) {
        if (!from.canMoveTo(to)) {
            return false;
        }
        return switch (role) {
            case ADMIN -> true;
            case RECEPTIONIST -> to == OrderStatus.CANCELLED
                    || to == OrderStatus.DELIVERED
                    || (from == OrderStatus.ASSIGNED && to == OrderStatus.NEW)
                    || (from == OrderStatus.COMPLETED && to == OrderStatus.IN_PROGRESS);
            case MECHANIC -> isAssignedMechanic && (
                    to == OrderStatus.IN_PROGRESS && from != OrderStatus.COMPLETED
                    || to == OrderStatus.WAITING_PARTS
                    || to == OrderStatus.COMPLETED);
        };
    }

    /** Списък със статусите, към които потребителят може да премести поръчката. */
    public static List<OrderStatus> allowedTargets(Role role, boolean isAssignedMechanic, OrderStatus from) {
        return Arrays.stream(OrderStatus.values())
                .filter(to -> to != OrderStatus.ASSIGNED) // ASSIGNED се слага само чрез разпределяне
                .filter(to -> canChange(role, isAssignedMechanic, from, to))
                .toList();
    }
}
