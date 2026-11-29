package bg.tuvarna.mechtech.service;

import bg.tuvarna.mechtech.model.RepairOrder;
import bg.tuvarna.mechtech.model.enums.NotificationType;
import bg.tuvarna.mechtech.model.enums.Role;
import bg.tuvarna.mechtech.repository.RepairOrderRepository;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Периодично проверява за просрочени поръчки и пуска известие
 * към рецепцията и към механика (само веднъж на поръчка).
 */
@Component
public class OverdueOrderChecker {

    private static final Logger log = LogManager.getLogger(OverdueOrderChecker.class);

    private final RepairOrderRepository orderRepository;
    private final NotificationService notifications;
    private final EventLogService eventLog;
    private final Clock clock;

    public OverdueOrderChecker(RepairOrderRepository orderRepository,
                               NotificationService notifications,
                               EventLogService eventLog,
                               Clock clock) {
        this.orderRepository = orderRepository;
        this.notifications = notifications;
        this.eventLog = eventLog;
        this.clock = clock;
    }

    @Scheduled(initialDelayString = "${app.overdue-check.initial-delay-ms:30000}",
               fixedDelayString = "${app.overdue-check.interval-ms:300000}")
    @Transactional
    public int checkOverdueOrders() {
        List<RepairOrder> overdue = orderRepository.findNewlyOverdue(LocalDateTime.now(clock));
        for (RepairOrder order : overdue) {
            String message = String.format("Поръчка #%d (%s) е просрочена - срокът беше %s, статус: %s.",
                    order.getId(), order.getCar().getLicensePlate(),
                    order.getDueDate().toLocalDate() + " " + order.getDueDate().toLocalTime().withNano(0),
                    order.getStatus().getLabel());
            notifications.notifyRole(Role.RECEPTIONIST, NotificationType.ORDER_OVERDUE, message, order, null);
            if (order.getMechanic() != null) {
                notifications.notifyUser(order.getMechanic().getUser(), NotificationType.ORDER_OVERDUE, message, order);
            }
            order.setOverdueNotified(true);
            eventLog.log("system", "ORDER_OVERDUE", "#" + order.getId());
        }
        if (!overdue.isEmpty()) {
            log.info("Намерени {} нови просрочени поръчки", overdue.size());
        }
        return overdue.size();
    }
}
