package bg.tuvarna.mechtech.service;

import bg.tuvarna.mechtech.model.MechanicProfile;
import bg.tuvarna.mechtech.model.Part;
import bg.tuvarna.mechtech.model.RepairOrder;
import bg.tuvarna.mechtech.model.enums.NotificationType;
import bg.tuvarna.mechtech.model.enums.OrderStatus;
import bg.tuvarna.mechtech.model.enums.Role;
import bg.tuvarna.mechtech.repository.MechanicProfileRepository;
import bg.tuvarna.mechtech.repository.PartRepository;
import bg.tuvarna.mechtech.repository.RepairOrderRepository;
import bg.tuvarna.mechtech.service.event.LowStockEvent;
import bg.tuvarna.mechtech.service.event.OrderAssignedEvent;
import bg.tuvarna.mechtech.service.event.OrderStatusChangedEvent;
import bg.tuvarna.mechtech.service.event.PartShortageEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Слуша събитията от бизнес логиката и създава известия (Observer).
 * Изпълнява се в същата транзакция - ако операцията се провали, няма и известие.
 */
@Component
public class NotificationEventListener {

    private final NotificationService notifications;
    private final RepairOrderRepository orderRepository;
    private final MechanicProfileRepository mechanicRepository;
    private final PartRepository partRepository;
    private final EventLogService eventLog;

    public NotificationEventListener(NotificationService notifications,
                                     RepairOrderRepository orderRepository,
                                     MechanicProfileRepository mechanicRepository,
                                     PartRepository partRepository,
                                     EventLogService eventLog) {
        this.notifications = notifications;
        this.orderRepository = orderRepository;
        this.mechanicRepository = mechanicRepository;
        this.partRepository = partRepository;
        this.eventLog = eventLog;
    }

    /** Приключен ремонт -> рецепцията да се обади на клиента, че колата е готова. */
    @EventListener
    public void onStatusChanged(OrderStatusChangedEvent event) {
        if (event.newStatus() != OrderStatus.COMPLETED) {
            return;
        }
        RepairOrder order = orderRepository.findDetailsById(event.orderId()).orElseThrow();
        var owner = order.getCar().getOwner();
        String message = String.format("Ремонтът по поръчка #%d е приключен - %s е готов за получаване. "
                        + "Клиент: %s, тел. %s. Сума: %.2f лв.",
                order.getId(), order.getCar().getDisplayName(), owner.getFullName(), owner.getPhone(),
                order.getTotalAmount());
        notifications.notifyRole(Role.RECEPTIONIST, NotificationType.ORDER_COMPLETED, message, order, null);
        // тук може да се закачи реално SMS/имейл към клиента - засега само се записва в лога
        eventLog.log("system", "CUSTOMER_NOTIFIED", owner.getPhone() + " - автомобил " + order.getCar().getLicensePlate()
                + " е готов (поръчка #" + order.getId() + ")");
    }

    /** Нова поръчка към механик. */
    @EventListener
    public void onAssigned(OrderAssignedEvent event) {
        RepairOrder order = orderRepository.findDetailsById(event.orderId()).orElseThrow();
        MechanicProfile mechanic = mechanicRepository.findWithUserById(event.mechanicId()).orElseThrow();
        String message = String.format("Имаш нова поръчка #%d - %s, приоритет: %s. Срок: %s.",
                order.getId(), order.getCar().getDisplayName(), order.getPriority().getLabel(),
                order.getDueDate().toLocalDate());
        notifications.notifyUser(mechanic.getUser(), NotificationType.ORDER_ASSIGNED, message, order);
    }

    /** Наличността падна под минимума -> рецепцията да поръча още. */
    @EventListener
    public void onLowStock(LowStockEvent event) {
        if (notifications.hasUnreadLowStock(event.partId())) {
            return; // вече има непрочетено известие за тази част
        }
        Part part = partRepository.findById(event.partId()).orElseThrow();
        String message = String.format("Ниска наличност: %s (%s) - остават %d бр., минимум %d. Поръчай от доставчик.",
                part.getName(), part.getPartNumber(), part.getQuantityInStock(), part.getMinQuantity());
        notifications.notifyRole(Role.RECEPTIONIST, NotificationType.LOW_STOCK, message, null, part);
    }

    /** Механикът не може да вземе нужната част за поръчка. */
    @EventListener
    public void onShortage(PartShortageEvent event) {
        Part part = partRepository.findById(event.partId()).orElseThrow();
        RepairOrder order = orderRepository.findById(event.orderId()).orElseThrow();
        String message = String.format("Недостатъчна наличност за поръчка #%d: нужни %d бр. %s (%s), налични %d. "
                        + "Поръчката чака части.",
                event.orderId(), event.requested(), part.getName(), part.getPartNumber(), event.available());
        notifications.notifyRole(Role.RECEPTIONIST, NotificationType.LOW_STOCK, message, order, part);
    }
}
