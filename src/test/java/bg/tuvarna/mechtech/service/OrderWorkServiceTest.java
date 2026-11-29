package bg.tuvarna.mechtech.service;

import bg.tuvarna.mechtech.exception.BusinessException;
import bg.tuvarna.mechtech.model.MechanicProfile;
import bg.tuvarna.mechtech.model.Part;
import bg.tuvarna.mechtech.model.RepairOrder;
import bg.tuvarna.mechtech.model.enums.OrderStatus;
import bg.tuvarna.mechtech.model.enums.Role;
import bg.tuvarna.mechtech.model.enums.Specialization;
import bg.tuvarna.mechtech.repository.PartRepository;
import bg.tuvarna.mechtech.repository.RepairOrderRepository;
import bg.tuvarna.mechtech.security.CurrentUserService;
import bg.tuvarna.mechtech.service.OrderWorkService.IssueResult;
import bg.tuvarna.mechtech.service.event.LowStockEvent;
import bg.tuvarna.mechtech.service.event.PartShortageEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;

import static bg.tuvarna.mechtech.TestData.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderWorkServiceTest {

    @Mock RepairOrderRepository orderRepository;
    @Mock PartRepository partRepository;
    @Mock CurrentUserService currentUser;
    @Mock ApplicationEventPublisher events;
    @Mock EventLogService eventLog;

    private OrderWorkService service;
    private MechanicProfile mechanic;
    private RepairOrder order;

    @BeforeEach
    void setUp() {
        service = new OrderWorkService(orderRepository, partRepository, currentUser, events, eventLog, Clock.systemDefaultZone());
        mechanic = mechanic(1, Specialization.BRAKES, 3, true);
        order = new RepairOrder();
        order.setId(10L);
        order.setCar(car(1, 0));
        order.setMechanic(mechanic);
        order.setStatus(OrderStatus.ASSIGNED);
        order.setDueDate(LocalDateTime.now().plusDays(1));
        lenient().when(orderRepository.findDetailsById(10L)).thenReturn(Optional.of(order));
        lenient().when(currentUser.get()).thenReturn(mechanic.getUser());
        lenient().when(currentUser.find()).thenReturn(Optional.of(mechanic.getUser()));
    }

    @Test
    void issuingPartReducesStockAddsToBillAndStartsWork() {
        Part pads = part(5, "BP-001", 5, 1, "85.50");
        when(partRepository.findById(5L)).thenReturn(Optional.of(pads));

        IssueResult result = service.issuePart(10L, 5L, 2);

        assertThat(result).isEqualTo(IssueResult.ISSUED);
        assertThat(pads.getQuantityInStock()).isEqualTo(3);
        assertThat(order.getPartsTotal()).isEqualByComparingTo("171.00");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.IN_PROGRESS);
        verify(events, never()).publishEvent(any(LowStockEvent.class));
    }

    @Test
    void issuingDownToMinimumPublishesLowStock() {
        Part pads = part(5, "BP-001", 3, 1, "10");
        when(partRepository.findById(5L)).thenReturn(Optional.of(pads));

        service.issuePart(10L, 5L, 2);

        verify(events).publishEvent(new LowStockEvent(5L));
    }

    @Test
    void notEnoughStockDoesNotIssueAndMovesToWaitingParts() {
        Part pads = part(5, "BP-001", 1, 1, "10");
        when(partRepository.findById(5L)).thenReturn(Optional.of(pads));

        IssueResult result = service.issuePart(10L, 5L, 4);

        assertThat(result).isEqualTo(IssueResult.SHORTAGE);
        assertThat(pads.getQuantityInStock()).isEqualTo(1);
        assertThat(order.getUsedParts()).isEmpty();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.WAITING_PARTS);
        verify(events).publishEvent(new PartShortageEvent(5L, 10L, 4, 1));
    }

    @Test
    void laborUsesMechanicHourlyRate() {
        service.addLabor(10L, "Смяна на накладки", new BigDecimal("2"));

        assertThat(order.getLaborEntries()).hasSize(1);
        assertThat(order.getLaborTotal()).isEqualByComparingTo("80.00");
    }

    @Test
    void returningPartPutsItBackInStock() {
        Part pads = part(5, "BP-001", 5, 1, "10");
        when(partRepository.findById(5L)).thenReturn(Optional.of(pads));
        service.issuePart(10L, 5L, 2);
        order.getUsedParts().getFirst().setId(77L);

        service.returnPart(10L, 77L);

        assertThat(pads.getQuantityInStock()).isEqualTo(5);
        assertThat(order.getPartsTotal()).isEqualByComparingTo("0");
    }

    @Test
    void otherUsersCannotEditOrder() {
        when(currentUser.get()).thenReturn(user(50, "maria", Role.RECEPTIONIST));
        assertThatThrownBy(() -> service.saveDiagnosis(10L, "x")).isInstanceOf(BusinessException.class);
    }

    @Test
    void finishedOrderCannotBeEdited() {
        order.setStatus(OrderStatus.COMPLETED);
        assertThatThrownBy(() -> service.addLabor(10L, "x", BigDecimal.ONE))
                .isInstanceOf(BusinessException.class).hasMessageContaining("приключена");
    }

    @Test
    void invalidHoursAreRejected() {
        assertThatThrownBy(() -> service.addLabor(10L, "x", new BigDecimal("-1"))).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> service.addLabor(10L, "x", new BigDecimal("500"))).isInstanceOf(BusinessException.class);
    }
}
