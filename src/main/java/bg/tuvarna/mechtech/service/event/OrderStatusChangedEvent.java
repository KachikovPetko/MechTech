package bg.tuvarna.mechtech.service.event;

import bg.tuvarna.mechtech.model.enums.OrderStatus;

/**
 * Събитие при смяна на статуса на поръчка (Observer pattern чрез Spring events).
 * Слушателите (напр. известията) реагират без OrderService да знае за тях.
 */
public record OrderStatusChangedEvent(Long orderId, OrderStatus oldStatus, OrderStatus newStatus) {
}
