package bg.tuvarna.mechtech.service.assignment;

import bg.tuvarna.mechtech.model.MechanicProfile;
import bg.tuvarna.mechtech.service.dto.MechanicWorkload;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static bg.tuvarna.mechtech.TestData.mechanic;
import static bg.tuvarna.mechtech.model.enums.Specialization.*;
import static org.assertj.core.api.Assertions.assertThat;

class SpecializationWorkloadStrategyTest {

    private final SpecializationWorkloadStrategy strategy = new SpecializationWorkloadStrategy();

    @Test
    @DisplayName("избира механик с нужната специализация, а не друг по-свободен")
    void prefersMatchingSpecialization() {
        MechanicProfile brakes = mechanic(1, BRAKES, 3, true);
        MechanicProfile engine = mechanic(2, ENGINE, 3, true);
        var candidates = List.of(new MechanicWorkload(brakes, 2), new MechanicWorkload(engine, 0));

        assertThat(strategy.selectMechanic(BRAKES, candidates)).contains(brakes);
    }

    @Test
    @DisplayName("измежду специалистите избира най-малко натоварения (по процент)")
    void picksLeastLoaded() {
        MechanicProfile busy = mechanic(1, BRAKES, 2, true);   // 1/2 = 50%
        MechanicProfile free = mechanic(2, BRAKES, 4, true);   // 1/4 = 25%
        var candidates = List.of(new MechanicWorkload(busy, 1), new MechanicWorkload(free, 1));

        assertThat(strategy.selectMechanic(BRAKES, candidates)).contains(free);
    }

    @Test
    @DisplayName("пропуска механици с пълен капацитет или отсъстващи")
    void skipsFullAndUnavailable() {
        MechanicProfile full = mechanic(1, ENGINE, 2, true);
        MechanicProfile away = mechanic(2, ENGINE, 5, false);
        var candidates = List.of(new MechanicWorkload(full, 2), new MechanicWorkload(away, 0));

        assertThat(strategy.selectMechanic(ENGINE, candidates)).isEmpty();
    }

    @Test
    @DisplayName("ако няма свободен специалист - дава на механик с обща специализация")
    void fallsBackToGeneral() {
        MechanicProfile fullSpecialist = mechanic(1, ELECTRICAL, 1, true);
        MechanicProfile general = mechanic(2, GENERAL, 3, true);
        var candidates = List.of(new MechanicWorkload(fullSpecialist, 1), new MechanicWorkload(general, 1));

        assertThat(strategy.selectMechanic(ELECTRICAL, candidates)).contains(general);
    }

    @Test
    @DisplayName("не дава на механик с друга тясна специализация")
    void doesNotAssignOtherSpecialist() {
        MechanicProfile bodywork = mechanic(1, BODYWORK, 3, true);
        Optional<MechanicProfile> result = strategy.selectMechanic(TRANSMISSION, List.of(new MechanicWorkload(bodywork, 0)));
        assertThat(result).isEmpty();
    }

    @Test
    void emptyListReturnsEmpty() {
        assertThat(strategy.selectMechanic(GENERAL, List.of())).isEmpty();
    }
}
