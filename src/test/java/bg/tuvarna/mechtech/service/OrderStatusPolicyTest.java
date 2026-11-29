package bg.tuvarna.mechtech.service;

import bg.tuvarna.mechtech.model.enums.OrderStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static bg.tuvarna.mechtech.model.enums.OrderStatus.*;
import static bg.tuvarna.mechtech.model.enums.Role.*;
import static org.assertj.core.api.Assertions.assertThat;

class OrderStatusPolicyTest {

    @ParameterizedTest(name = "{0} -> {1} позволено = {2}")
    @CsvSource({
            "NEW, ASSIGNED, true",
            "NEW, COMPLETED, false",
            "ASSIGNED, IN_PROGRESS, true",
            "IN_PROGRESS, WAITING_PARTS, true",
            "WAITING_PARTS, COMPLETED, false",
            "COMPLETED, DELIVERED, true",
            "DELIVERED, IN_PROGRESS, false",
            "CANCELLED, NEW, false"
    })
    void statusTransitions(OrderStatus from, OrderStatus to, boolean allowed) {
        assertThat(from.canMoveTo(to)).isEqualTo(allowed);
    }

    @Test
    void mechanicCanWorkOnlyOnOwnOrder() {
        assertThat(OrderStatusPolicy.canChange(MECHANIC, true, ASSIGNED, IN_PROGRESS)).isTrue();
        assertThat(OrderStatusPolicy.canChange(MECHANIC, false, ASSIGNED, IN_PROGRESS)).isFalse();
    }

    @Test
    void mechanicCannotDeliverOrCancel() {
        assertThat(OrderStatusPolicy.canChange(MECHANIC, true, COMPLETED, DELIVERED)).isFalse();
        assertThat(OrderStatusPolicy.canChange(MECHANIC, true, IN_PROGRESS, CANCELLED)).isFalse();
    }

    @Test
    void receptionistDeliversButDoesNotRepair() {
        assertThat(OrderStatusPolicy.canChange(RECEPTIONIST, false, COMPLETED, DELIVERED)).isTrue();
        assertThat(OrderStatusPolicy.canChange(RECEPTIONIST, false, IN_PROGRESS, COMPLETED)).isFalse();
        assertThat(OrderStatusPolicy.canChange(RECEPTIONIST, false, COMPLETED, IN_PROGRESS)).isTrue();
    }

    @Test
    void adminCanDoAnyAllowedTransitionButNotInvalidOnes() {
        assertThat(OrderStatusPolicy.canChange(ADMIN, false, IN_PROGRESS, COMPLETED)).isTrue();
        assertThat(OrderStatusPolicy.canChange(ADMIN, false, DELIVERED, NEW)).isFalse();
    }

    @Test
    void allowedTargetsNeverContainAssigned() {
        assertThat(OrderStatusPolicy.allowedTargets(ADMIN, false, NEW)).containsExactly(CANCELLED);
        assertThat(OrderStatusPolicy.allowedTargets(MECHANIC, true, IN_PROGRESS))
                .containsExactlyInAnyOrder(WAITING_PARTS, COMPLETED);
    }
}
