package bg.tuvarna.mechtech.integration;

import bg.tuvarna.mechtech.AbstractIntegrationTest;
import bg.tuvarna.mechtech.model.Part;
import bg.tuvarna.mechtech.model.enums.NotificationType;
import bg.tuvarna.mechtech.repository.NotificationRepository;
import bg.tuvarna.mechtech.repository.PartRepository;
import bg.tuvarna.mechtech.service.OverdueOrderChecker;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OverdueAndLockingIntegrationTest extends AbstractIntegrationTest {

    @Autowired OverdueOrderChecker checker;
    @Autowired NotificationRepository notifications;
    @Autowired PartRepository partRepository;

    private void insertOrder(String status, String dueOffset) {
        jdbc.update("insert into customer(first_name, last_name, phone) values ('Иван','Петров','0888')");
        jdbc.update("insert into car(owner_id, license_plate, make, model) values (1, 'B0001AA', 'Opel', 'Astra')");
        jdbc.update("insert into repair_order(car_id, mileage, problem_description, priority, status, required_specialization, due_date) "
                + "values (1, 1000, 'тест', 'HIGH', ?, 'GENERAL', now() + cast(? as interval))", status, dueOffset);
    }

    @Test
    void overdueOrderNotifiesOnlyOnce() {
        insertOrder("NEW", "-2 days");

        assertThat(checker.checkOverdueOrders()).isEqualTo(1);
        assertThat(checker.checkOverdueOrders()).isZero();
        assertThat(notifications.findAll()).singleElement()
                .satisfies(n -> assertThat(n.getType()).isEqualTo(NotificationType.ORDER_OVERDUE));
    }

    @Test
    void finishedOrdersAreNeverOverdue() {
        insertOrder("COMPLETED", "-2 days");
        assertThat(checker.checkOverdueOrders()).isZero();
    }

    @Test
    void concurrentUpdateOfSamePartIsRejected() {
        Part part = new Part();
        part.setPartNumber("X-1");
        part.setName("Тест");
        part.setUnitPrice(BigDecimal.TEN);
        part.setQuantityInStock(5);
        Long id = partRepository.save(part).getId();

        // двама потребители зареждат една и съща част
        Part first = partRepository.findById(id).orElseThrow();
        Part second = partRepository.findById(id).orElseThrow();

        first.setQuantityInStock(4);
        partRepository.save(first);

        second.setQuantityInStock(3);
        assertThatThrownBy(() -> partRepository.save(second))
                .isInstanceOf(ObjectOptimisticLockingFailureException.class);
        assertThat(partRepository.findById(id).orElseThrow().getQuantityInStock()).isEqualTo(4);
    }
}
