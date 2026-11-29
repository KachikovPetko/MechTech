package bg.tuvarna.mechtech.service;

import bg.tuvarna.mechtech.exception.BusinessException;
import bg.tuvarna.mechtech.model.AppUser;
import bg.tuvarna.mechtech.model.Car;
import bg.tuvarna.mechtech.model.LaborEntry;
import bg.tuvarna.mechtech.model.MechanicProfile;
import bg.tuvarna.mechtech.model.RepairOrder;
import bg.tuvarna.mechtech.model.enums.OrderStatus;
import bg.tuvarna.mechtech.model.enums.Priority;
import bg.tuvarna.mechtech.model.enums.Role;
import bg.tuvarna.mechtech.model.enums.Specialization;
import bg.tuvarna.mechtech.repository.RepairOrderRepository;
import bg.tuvarna.mechtech.security.CurrentUserService;
import bg.tuvarna.mechtech.service.assignment.SpecializationWorkloadStrategy;
import bg.tuvarna.mechtech.service.dto.MechanicWorkload;
import bg.tuvarna.mechtech.service.event.OrderAssignedEvent;
import bg.tuvarna.mechtech.service.event.OrderStatusChangedEvent;
import bg.tuvarna.mechtech.web.form.OrderForm;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import java.util.Optional;

import static bg.tuvarna.mechtech.TestData.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    private static final ZoneId SOFIA = ZoneId.of("Europe/Sofia");
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 20, 10, 0);

    @Mock RepairOrderRepository orderRepository;
    @Mock CarService carService;
    @Mock MechanicService mechanicService;
    @Mock CurrentUserService currentUser;
    @Mock ApplicationEventPublisher events;
    @Mock EventLogService eventLog;

    private OrderService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(NOW.atZone(SOFIA).toInstant(), SOFIA);
        service = new OrderService(orderRepository, carService, mechanicService, new SpecializationWorkloadStrategy(),
                currentUser, events, eventLog, clock);
    }

    private OrderForm form(Priority priority, Specialization spec, int mileage, boolean autoAssign) {
        OrderForm f = new OrderForm();
        f.setCarId(1L);
        f.setMileage(mileage);
        f.setProblemDescription("Скърцат спирачките");
        f.setPriority(priority);
        f.setRequiredSpecialization(spec);
        f.setAutoAssign(autoAssign);
        return f;
    }

    @Test
    void createSetsDueDateFromPriorityAndUpdatesMileage() {
        Car car = car(1, 100_000);
        when(carService.findById(1L)).thenReturn(car);

        RepairOrder order = service.create(form(Priority.HIGH, Specialization.BRAKES, 101_000, false));

        assertThat(order.getDueDate()).isEqualTo(NOW.plusDays(2));
        assertThat(order.getStatus()).isEqualTo(OrderStatus.NEW);
        assertThat(car.getCurrentMileage()).isEqualTo(101_000);
        verify(orderRepository).save(order);
    }

    @Test
    void createRejectsMileageLowerThanLastKnown() {
        when(carService.findById(1L)).thenReturn(car(1, 100_000));

        assertThatThrownBy(() -> service.create(form(Priority.NORMAL, Specialization.GENERAL, 50_000, false)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("по-малък");
        verify(orderRepository, never()).save(any());
    }

    @Test
    void createWithAutoAssignPicksSpecialistAndPublishesEvents() {
        when(carService.findById(1L)).thenReturn(car(1, 0));
        MechanicProfile brakes = mechanic(5, Specialization.BRAKES, 3, true);
        when(mechanicService.findAllWithWorkload()).thenReturn(List.of(
                new MechanicWorkload(mechanic(4, Specialization.ENGINE, 3, true), 0),
                new MechanicWorkload(brakes, 1)));

        RepairOrder order = service.create(form(Priority.NORMAL, Specialization.BRAKES, 10, true));

        assertThat(order.getMechanic()).isSameAs(brakes);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.ASSIGNED);
        verify(events).publishEvent(any(OrderAssignedEvent.class));
        verify(events).publishEvent(any(OrderStatusChangedEvent.class));
    }

    @Test
    void createWithoutFreeMechanicStaysNew() {
        when(carService.findById(1L)).thenReturn(car(1, 0));
        when(mechanicService.findAllWithWorkload()).thenReturn(List.of());

        RepairOrder order = service.create(form(Priority.NORMAL, Specialization.ENGINE, 10, true));

        assertThat(order.getMechanic()).isNull();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.NEW);
    }

    private RepairOrder orderInProgressOf(MechanicProfile mechanic) {
        RepairOrder order = new RepairOrder();
        order.setId(10L);
        order.setCar(car(1, 0));
        order.setMechanic(mechanic);
        order.setStatus(OrderStatus.IN_PROGRESS);
        order.setDueDate(NOW.plusDays(1));
        return order;
    }

    @Test
    void mechanicCannotCompleteWithoutDiagnosisAndLabor() {
        MechanicProfile mech = mechanic(1, Specialization.BRAKES, 3, true);
        RepairOrder order = orderInProgressOf(mech);
        when(orderRepository.findDetailsById(10L)).thenReturn(Optional.of(order));
        when(currentUser.get()).thenReturn(mech.getUser());

        assertThatThrownBy(() -> service.changeStatus(10L, OrderStatus.COMPLETED))
                .isInstanceOf(BusinessException.class).hasMessageContaining("диагностика");

        order.setDiagnosis("Износени накладки");
        assertThatThrownBy(() -> service.changeStatus(10L, OrderStatus.COMPLETED))
                .isInstanceOf(BusinessException.class).hasMessageContaining("труд");
    }

    @Test
    void completingSetsTimestampAndPublishesEvent() {
        MechanicProfile mech = mechanic(1, Specialization.BRAKES, 3, true);
        RepairOrder order = orderInProgressOf(mech);
        order.setDiagnosis("Износени накладки");
        LaborEntry labor = new LaborEntry();
        labor.setHours(BigDecimal.ONE);
        labor.setHourlyRate(new BigDecimal("40"));
        order.addLaborEntry(labor);
        when(orderRepository.findDetailsById(10L)).thenReturn(Optional.of(order));
        when(currentUser.get()).thenReturn(mech.getUser());

        service.changeStatus(10L, OrderStatus.COMPLETED);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.COMPLETED);
        assertThat(order.getCompletedAt()).isEqualTo(NOW);
        assertThat(order.getTotalAmount()).isEqualByComparingTo("40");
        verify(events).publishEvent(new OrderStatusChangedEvent(10L, OrderStatus.IN_PROGRESS, OrderStatus.COMPLETED));
    }

    @Test
    void otherMechanicCannotChangeStatus() {
        RepairOrder order = orderInProgressOf(mechanic(1, Specialization.BRAKES, 3, true));
        AppUser stranger = user(999, "other", Role.MECHANIC);
        when(orderRepository.findDetailsById(10L)).thenReturn(Optional.of(order));
        when(currentUser.get()).thenReturn(stranger);

        assertThatThrownBy(() -> service.changeStatus(10L, OrderStatus.WAITING_PARTS))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void manualAssignRejectsFullMechanic() {
        RepairOrder order = new RepairOrder();
        order.setId(10L);
        order.setStatus(OrderStatus.NEW);
        MechanicProfile mech = mechanic(3, Specialization.ENGINE, 2, true);
        when(orderRepository.findDetailsById(10L)).thenReturn(Optional.of(order));
        when(mechanicService.findById(3L)).thenReturn(mech);
        when(mechanicService.activeOrdersCount(3L)).thenReturn(2L);

        assertThatThrownBy(() -> service.assignTo(10L, 3L))
                .isInstanceOf(BusinessException.class).hasMessageContaining("капацитет");
    }
}
