package bg.tuvarna.mechtech.model;

import bg.tuvarna.mechtech.model.enums.OrderStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static bg.tuvarna.mechtech.TestData.part;
import static org.assertj.core.api.Assertions.assertThat;

class RepairOrderTest {

    @Test
    void totalsAreLaborPlusParts() {
        RepairOrder order = new RepairOrder();

        LaborEntry labor = new LaborEntry();
        labor.setHours(new BigDecimal("1.5"));
        labor.setHourlyRate(new BigDecimal("40.00"));
        order.addLaborEntry(labor);

        OrderPart used = new OrderPart();
        used.setPart(part(1, "BP-1", 5, 1, "85.50"));
        used.setQuantity(2);
        used.setUnitPrice(new BigDecimal("85.50"));
        order.addUsedPart(used);

        assertThat(order.getLaborTotal()).isEqualByComparingTo("60.00");
        assertThat(order.getPartsTotal()).isEqualByComparingTo("171.00");
        assertThat(order.getTotalAmount()).isEqualByComparingTo("231.00");
    }

    @Test
    void laborTotalIsRoundedToStotinki() {
        LaborEntry labor = new LaborEntry();
        labor.setHours(new BigDecimal("0.33"));
        labor.setHourlyRate(new BigDecimal("45.55"));
        assertThat(labor.getTotal()).isEqualByComparingTo("15.03");
    }

    @Test
    void overdueOnlyWhenNotFinished() {
        RepairOrder order = new RepairOrder();
        order.setDueDate(LocalDateTime.now().minusHours(1));
        order.setStatus(OrderStatus.IN_PROGRESS);
        assertThat(order.isOverdue()).isTrue();

        order.setStatus(OrderStatus.COMPLETED);
        assertThat(order.isOverdue()).isFalse();

        order.setStatus(OrderStatus.ASSIGNED);
        order.setDueDate(LocalDateTime.now().plusDays(1));
        assertThat(order.isOverdue()).isFalse();
    }

    @Test
    void partIsLowStockAtOrBelowMinimum() {
        assertThat(part(1, "A", 2, 2, "1").isLowStock()).isTrue();
        assertThat(part(1, "A", 3, 2, "1").isLowStock()).isFalse();
    }
}
