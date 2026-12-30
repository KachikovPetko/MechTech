package bg.tuvarna.mechtech.service;

import bg.tuvarna.mechtech.exception.BusinessException;
import bg.tuvarna.mechtech.exception.NotFoundException;
import bg.tuvarna.mechtech.model.AppUser;
import bg.tuvarna.mechtech.model.Car;
import bg.tuvarna.mechtech.model.MechanicProfile;
import bg.tuvarna.mechtech.model.RepairOrder;
import bg.tuvarna.mechtech.model.enums.CarZone;
import bg.tuvarna.mechtech.model.enums.OrderStatus;
import bg.tuvarna.mechtech.model.enums.Role;
import bg.tuvarna.mechtech.repository.OrderSpecifications;
import bg.tuvarna.mechtech.repository.RepairOrderRepository;
import bg.tuvarna.mechtech.security.CurrentUserService;
import bg.tuvarna.mechtech.service.assignment.AssignmentStrategy;
import bg.tuvarna.mechtech.service.dto.MechanicWorkload;
import bg.tuvarna.mechtech.service.dto.OrderFilter;
import bg.tuvarna.mechtech.service.event.OrderAssignedEvent;
import bg.tuvarna.mechtech.service.event.OrderStatusChangedEvent;
import bg.tuvarna.mechtech.web.form.OrderForm;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Бизнес логика за ремонтните поръчки. */
@Service
public class OrderService {

    static final int OWNER_LINK_DAYS = 30;

    private final RepairOrderRepository orderRepository;
    private final CarService carService;
    private final MechanicService mechanicService;
    private final AssignmentStrategy assignmentStrategy;
    private final CurrentUserService currentUser;
    private final ApplicationEventPublisher events;
    private final EventLogService eventLog;
    private final Clock clock;

    public OrderService(RepairOrderRepository orderRepository,
                        CarService carService,
                        MechanicService mechanicService,
                        AssignmentStrategy assignmentStrategy,
                        CurrentUserService currentUser,
                        ApplicationEventPublisher events,
                        EventLogService eventLog,
                        Clock clock) {
        this.orderRepository = orderRepository;
        this.carService = carService;
        this.mechanicService = mechanicService;
        this.assignmentStrategy = assignmentStrategy;
        this.currentUser = currentUser;
        this.events = events;
        this.eventLog = eventLog;
        this.clock = clock;
    }

    // ------------------------------------------------------------------ четене

    @Transactional(readOnly = true)
    public List<RepairOrder> search(OrderFilter filter) {
        return orderRepository.findAll(OrderSpecifications.matching(filter), Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    /** Пълни данни за поръчката - кола, клиент, механик, труд и части. */
    @Transactional(readOnly = true)
    public RepairOrder findDetails(Long id) {
        RepairOrder order = orderRepository.findDetailsById(id)
                .orElseThrow(() -> new NotFoundException("Поръчка", id));
        order.getLaborEntries().forEach(l -> {
            if (l.getMechanic() != null) l.getMechanic().getUser().getFullName();
        });
        order.getUsedParts().forEach(p -> p.getPart().getName());
        return order;
    }

    @Transactional(readOnly = true)
    public List<RepairOrder> historyForCar(Long carId) {
        return orderRepository.findHistoryForCar(carId);
    }

    @Transactional(readOnly = true)
    public List<RepairOrder> activeOrdersOfMechanic(Long mechanicId) {
        return orderRepository.findByMechanicAndStatuses(mechanicId, OrderStatus.active());
    }

    /** Поръчките, които още са в сервиза (и готовите, които чакат да бъдат взети). */
    @Transactional(readOnly = true)
    public List<RepairOrder> openOrders() {
        Set<OrderStatus> open = EnumSet.of(OrderStatus.NEW, OrderStatus.COMPLETED);
        open.addAll(OrderStatus.active());
        return orderRepository.findByStatuses(open);
    }

    /** Личният линк на собственика; спира да работи месец след като колата е взета. */
    @Transactional(readOnly = true)
    public RepairOrder findForOwner(UUID token) {
        return orderRepository.findByTrackToken(token)
                .filter(o -> o.getDeliveredAt() == null || o.getDeliveredAt().isAfter(LocalDateTime.now(clock).minusDays(OWNER_LINK_DAYS)))
                .orElseThrow(() -> new NotFoundException("Няма ремонт с този линк или линкът вече не е активен"));
    }

    /** Механикът вижда само поръчките, които са му разпределени. */
    public boolean canView(RepairOrder order, AppUser user) {
        return user.getRole() != Role.MECHANIC || isAssignedMechanic(order, user);
    }

    /** Посочва проблемните части в 3D изгледа; null - пак да се определят автоматично. */
    @Transactional
    public void markProblemZones(Long orderId, Collection<CarZone> zones) {
        RepairOrder order = getForUpdate(orderId);
        if (order.getStatus().isFinal()) {
            throw new BusinessException("Поръчката е приключена и частите не могат да се променят");
        }
        order.setProblemZones(zones);
        eventLog.log("ORDER_ZONES", "#" + orderId + " " + (zones == null ? "автоматично" : zones));
    }

    // ------------------------------------------------------------------ създаване

    @Transactional
    public RepairOrder create(OrderForm form) {
        Car car = carService.findById(form.getCarId());
        if (car.getCurrentMileage() != null && form.getMileage() < car.getCurrentMileage()) {
            throw new BusinessException("Пробегът (" + form.getMileage() + " км) е по-малък от последно записания ("
                    + car.getCurrentMileage() + " км)");
        }

        LocalDateTime now = LocalDateTime.now(clock);
        RepairOrder order = new RepairOrder();
        order.setCar(car);
        order.setMileage(form.getMileage());
        order.setProblemDescription(form.getProblemDescription().trim());
        order.setPriority(form.getPriority());
        order.setRequiredSpecialization(form.getRequiredSpecialization());
        order.setCreatedAt(now);
        order.setCreatedBy(currentUser.find().orElse(null));
        order.setDueDate(form.getDueDate() != null
                ? form.getDueDate()
                : now.plusDays(form.getPriority().getDaysToComplete()));
        if (order.getDueDate().isBefore(now)) {
            throw new BusinessException("Крайният срок не може да е в миналото");
        }
        orderRepository.save(order);
        car.setCurrentMileage(form.getMileage());

        eventLog.log("ORDER_CREATED", "#" + order.getId() + " " + car.getLicensePlate()
                + " приоритет " + order.getPriority() + ", " + order.getRequiredSpecialization());

        if (form.isAutoAssign()) {
            tryAutoAssign(order);
        }
        return order;
    }

    // ------------------------------------------------------------------ разпределяне

    /**
     * Автоматично разпределяне според специализацията и заетостта.
     * Връща true ако е намерен свободен механик.
     */
    @Transactional
    public boolean autoAssign(Long orderId) {
        RepairOrder order = getForUpdate(orderId);
        if (order.getStatus() != OrderStatus.NEW) {
            throw new BusinessException("Само нови поръчки могат да се разпределят автоматично");
        }
        return tryAutoAssign(order);
    }

    @Transactional
    public void assignTo(Long orderId, Long mechanicId) {
        RepairOrder order = getForUpdate(orderId);
        if (order.getStatus() != OrderStatus.NEW && order.getStatus() != OrderStatus.ASSIGNED) {
            throw new BusinessException("Поръчката вече се работи и не може да се преразпредели");
        }
        MechanicProfile mechanic = mechanicService.findById(mechanicId);
        if (!mechanic.isAvailable() || !mechanic.getUser().isEnabled()) {
            throw new BusinessException("Механикът " + mechanic.getUser().getFullName() + " не е на линия");
        }
        boolean sameMechanic = order.getMechanic() != null && order.getMechanic().getId().equals(mechanicId);
        if (!sameMechanic && mechanicService.activeOrdersCount(mechanicId) >= mechanic.getMaxActiveOrders()) {
            throw new BusinessException("Механикът " + mechanic.getUser().getFullName() + " е с пълен капацитет");
        }
        assign(order, mechanic, "ръчно");
    }

    private boolean tryAutoAssign(RepairOrder order) {
        List<MechanicWorkload> candidates = mechanicService.findAllWithWorkload();
        Optional<MechanicProfile> selected = assignmentStrategy.selectMechanic(order.getRequiredSpecialization(), candidates);
        if (selected.isEmpty()) {
            eventLog.warn("ORDER_NOT_ASSIGNED", "#" + order.getId() + " няма свободен механик за "
                    + order.getRequiredSpecialization());
            return false;
        }
        assign(order, selected.get(), "автоматично");
        return true;
    }

    private void assign(RepairOrder order, MechanicProfile mechanic, String how) {
        OrderStatus old = order.getStatus();
        order.setMechanic(mechanic);
        order.setStatus(OrderStatus.ASSIGNED);
        eventLog.log("ORDER_ASSIGNED", "#" + order.getId() + " -> " + mechanic.getUser().getUsername() + " (" + how + ")");
        events.publishEvent(new OrderAssignedEvent(order.getId(), mechanic.getId()));
        if (old != OrderStatus.ASSIGNED) {
            events.publishEvent(new OrderStatusChangedEvent(order.getId(), old, OrderStatus.ASSIGNED));
        }
    }

    // ------------------------------------------------------------------ статус

    @Transactional
    public void changeStatus(Long orderId, OrderStatus target) {
        RepairOrder order = getForUpdate(orderId);
        AppUser user = currentUser.get();
        OrderStatus old = order.getStatus();

        if (!OrderStatusPolicy.canChange(user.getRole(), isAssignedMechanic(order, user), old, target)) {
            throw new BusinessException("Не може да се смени статусът от \"" + old.getLabel()
                    + "\" на \"" + target.getLabel() + "\"");
        }
        if (target == OrderStatus.COMPLETED) {
            if (order.getDiagnosis() == null || order.getDiagnosis().isBlank()) {
                throw new BusinessException("Преди да приключиш поръчката въведи диагностика");
            }
            if (order.getLaborEntries().isEmpty()) {
                throw new BusinessException("Преди да приключиш поръчката въведи извършения труд");
            }
        }
        LocalDateTime now = LocalDateTime.now(clock);
        switch (target) {
            case NEW -> order.setMechanic(null);
            case IN_PROGRESS -> {
                if (order.getStartedAt() == null) order.setStartedAt(now);
                order.setCompletedAt(null);
            }
            case COMPLETED -> {
                order.recalculateTotals();
                order.setCompletedAt(now);
            }
            case DELIVERED -> order.setDeliveredAt(now);
            default -> { }
        }
        order.setStatus(target);

        eventLog.log("ORDER_STATUS", "#" + orderId + " " + old + " -> " + target);
        events.publishEvent(new OrderStatusChangedEvent(orderId, old, target));
    }

    @Transactional(readOnly = true)
    public List<OrderStatus> allowedTransitions(RepairOrder order, AppUser user) {
        return OrderStatusPolicy.allowedTargets(user.getRole(), isAssignedMechanic(order, user), order.getStatus());
    }

    public boolean isAssignedMechanic(RepairOrder order, AppUser user) {
        return user.getRole() == Role.MECHANIC
                && order.getMechanic() != null
                && order.getMechanic().getUser().getId().equals(user.getId());
    }

    RepairOrder getForUpdate(Long orderId) {
        return orderRepository.findDetailsById(orderId)
                .orElseThrow(() -> new NotFoundException("Поръчка", orderId));
    }
}
