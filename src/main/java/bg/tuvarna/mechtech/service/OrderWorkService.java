package bg.tuvarna.mechtech.service;

import bg.tuvarna.mechtech.exception.BusinessException;
import bg.tuvarna.mechtech.exception.NotFoundException;
import bg.tuvarna.mechtech.model.*;
import bg.tuvarna.mechtech.model.enums.OrderStatus;
import bg.tuvarna.mechtech.model.enums.Role;
import bg.tuvarna.mechtech.repository.PartRepository;
import bg.tuvarna.mechtech.repository.RepairOrderRepository;
import bg.tuvarna.mechtech.security.CurrentUserService;
import bg.tuvarna.mechtech.service.event.LowStockEvent;
import bg.tuvarna.mechtech.service.event.OrderStatusChangedEvent;
import bg.tuvarna.mechtech.service.event.PartShortageEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;

/**
 * Работа по поръчката от механика: диагностика, извършен труд и вложени части.
 * Тук се изписват частите от склада и се преизчислява дължимата сума.
 */
@Service
public class OrderWorkService {

    public enum IssueResult { ISSUED, SHORTAGE }

    private final RepairOrderRepository orderRepository;
    private final PartRepository partRepository;
    private final CurrentUserService currentUser;
    private final ApplicationEventPublisher events;
    private final EventLogService eventLog;
    private final Clock clock;

    public OrderWorkService(RepairOrderRepository orderRepository,
                            PartRepository partRepository,
                            CurrentUserService currentUser,
                            ApplicationEventPublisher events,
                            EventLogService eventLog,
                            Clock clock) {
        this.orderRepository = orderRepository;
        this.partRepository = partRepository;
        this.currentUser = currentUser;
        this.events = events;
        this.eventLog = eventLog;
        this.clock = clock;
    }

    @Transactional
    public void saveDiagnosis(Long orderId, String diagnosis) {
        if (diagnosis == null || diagnosis.isBlank()) {
            throw new BusinessException("Диагностиката не може да е празна");
        }
        RepairOrder order = loadEditable(orderId);
        order.setDiagnosis(diagnosis.trim());
        startIfAssigned(order);
        eventLog.log("ORDER_DIAGNOSIS", "#" + orderId);
    }

    @Transactional
    public void addLabor(Long orderId, String description, BigDecimal hours) {
        if (description == null || description.isBlank()) {
            throw new BusinessException("Опиши какво е направено");
        }
        if (hours == null || hours.signum() <= 0 || hours.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new BusinessException("Часовете трябва да са между 0 и 100");
        }
        RepairOrder order = loadEditable(orderId);
        MechanicProfile mechanic = order.getMechanic();

        LaborEntry entry = new LaborEntry();
        entry.setDescription(description.trim());
        entry.setHours(hours);
        entry.setMechanic(mechanic);
        entry.setHourlyRate(mechanic.getHourlyRate());
        entry.setCreatedAt(LocalDateTime.now(clock));
        order.addLaborEntry(entry);
        startIfAssigned(order);

        eventLog.log("LABOR_ADDED", "#" + orderId + " " + hours + "ч x " + mechanic.getHourlyRate() + " лв");
    }

    @Transactional
    public void removeLabor(Long orderId, Long laborId) {
        RepairOrder order = loadEditable(orderId);
        boolean removed = order.getLaborEntries().removeIf(l -> l.getId().equals(laborId));
        if (!removed) {
            throw new NotFoundException("Запис за труд", laborId);
        }
        order.recalculateTotals();
        eventLog.log("LABOR_REMOVED", "#" + orderId + " запис " + laborId);
    }

    /**
     * Изписване на част от склада към поръчката.
     * Ако няма достатъчно наличност - не се изписва, поръчката минава в "Чака части"
     * и се пуска събитие за недостиг (оттам идва известието).
     */
    @Transactional
    public IssueResult issuePart(Long orderId, Long partId, int quantity) {
        if (quantity <= 0) {
            throw new BusinessException("Количеството трябва да е поне 1");
        }
        RepairOrder order = loadEditable(orderId);
        Part part = partRepository.findById(partId).orElseThrow(() -> new NotFoundException("Част", partId));

        if (part.getQuantityInStock() < quantity) {
            eventLog.warn("PART_SHORTAGE", "#" + orderId + " иска " + quantity + " бр. " + part.getPartNumber()
                    + ", налични " + part.getQuantityInStock());
            events.publishEvent(new PartShortageEvent(partId, orderId, quantity, part.getQuantityInStock()));
            if (order.getStatus() == OrderStatus.IN_PROGRESS || order.getStatus() == OrderStatus.ASSIGNED) {
                OrderStatus old = order.getStatus();
                order.setStatus(OrderStatus.WAITING_PARTS);
                events.publishEvent(new OrderStatusChangedEvent(orderId, old, OrderStatus.WAITING_PARTS));
            }
            return IssueResult.SHORTAGE;
        }

        part.setQuantityInStock(part.getQuantityInStock() - quantity);

        OrderPart used = new OrderPart();
        used.setPart(part);
        used.setQuantity(quantity);
        used.setUnitPrice(part.getUnitPrice());
        used.setIssuedAt(LocalDateTime.now(clock));
        used.setIssuedBy(currentUser.find().orElse(null));
        order.addUsedPart(used);
        startIfAssigned(order);

        eventLog.log("PART_ISSUED", quantity + " бр. " + part.getPartNumber() + " -> #" + orderId
                + ", остават " + part.getQuantityInStock());
        if (part.isLowStock()) {
            events.publishEvent(new LowStockEvent(part.getId()));
        }
        return IssueResult.ISSUED;
    }

    /** Връщане на изписана част обратно в склада (грешно изписване). */
    @Transactional
    public void returnPart(Long orderId, Long orderPartId) {
        RepairOrder order = loadEditable(orderId);
        OrderPart used = order.getUsedParts().stream()
                .filter(p -> p.getId().equals(orderPartId))
                .findFirst()
                .orElseThrow(() -> new NotFoundException("Изписана част", orderPartId));
        Part part = used.getPart();
        part.setQuantityInStock(part.getQuantityInStock() + used.getQuantity());
        order.getUsedParts().remove(used);
        order.recalculateTotals();
        eventLog.log("PART_RETURNED", used.getQuantity() + " бр. " + part.getPartNumber() + " от #" + orderId);
    }

    /** Ако механикът започне да въвежда работа по разпределена поръчка - тя минава в "В ремонт". */
    private void startIfAssigned(RepairOrder order) {
        if (order.getStatus() == OrderStatus.ASSIGNED) {
            order.setStatus(OrderStatus.IN_PROGRESS);
            order.setStartedAt(LocalDateTime.now(clock));
            events.publishEvent(new OrderStatusChangedEvent(order.getId(), OrderStatus.ASSIGNED, OrderStatus.IN_PROGRESS));
        }
    }

    /** Поръчката може да се редактира само от механика ѝ (или админ) и докато не е приключена. */
    private RepairOrder loadEditable(Long orderId) {
        RepairOrder order = orderRepository.findDetailsById(orderId)
                .orElseThrow(() -> new NotFoundException("Поръчка", orderId));
        AppUser user = currentUser.get();
        boolean isOwner = order.getMechanic() != null && order.getMechanic().getUser().getId().equals(user.getId());
        if (user.getRole() != Role.ADMIN && !isOwner) {
            throw new BusinessException("Само механикът на поръчката може да въвежда работа по нея");
        }
        if (order.getMechanic() == null) {
            throw new BusinessException("Поръчката още не е разпределена към механик");
        }
        if (order.getStatus().isFinal()) {
            throw new BusinessException("Поръчката е приключена и не може да се променя");
        }
        return order;
    }
}
