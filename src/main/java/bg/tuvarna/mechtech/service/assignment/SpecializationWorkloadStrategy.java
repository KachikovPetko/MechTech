package bg.tuvarna.mechtech.service.assignment;

import bg.tuvarna.mechtech.model.MechanicProfile;
import bg.tuvarna.mechtech.model.enums.Specialization;
import bg.tuvarna.mechtech.service.dto.MechanicWorkload;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Разпределение според специализацията и заетостта:
 * 1. Само механици на линия, които имат свободен капацитет.
 * 2. Първо се търси механик с нужната специализация.
 * 3. Ако няма свободен такъв - механик с обща специализация (GENERAL).
 * 4. Измежду подходящите се избира най-малко натовареният (процент, после брой поръчки).
 */
@Component
public class SpecializationWorkloadStrategy implements AssignmentStrategy {

    private static final Comparator<MechanicWorkload> LEAST_LOADED = Comparator
            .comparingInt(MechanicWorkload::loadPercent)
            .thenComparingLong(MechanicWorkload::activeOrders)
            .thenComparing(w -> w.profile().getId());

    @Override
    public Optional<MechanicProfile> selectMechanic(Specialization required, List<MechanicWorkload> candidates) {
        List<MechanicWorkload> free = candidates.stream()
                .filter(MechanicWorkload::hasFreeCapacity)
                .toList();

        Optional<MechanicProfile> specialist = pickLeastLoaded(free, required);
        if (specialist.isPresent() || required == Specialization.GENERAL) {
            return specialist;
        }
        return pickLeastLoaded(free, Specialization.GENERAL);
    }

    private Optional<MechanicProfile> pickLeastLoaded(List<MechanicWorkload> free, Specialization specialization) {
        return free.stream()
                .filter(w -> w.profile().getSpecialization() == specialization)
                .min(LEAST_LOADED)
                .map(MechanicWorkload::profile);
    }
}
