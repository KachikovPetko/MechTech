package bg.tuvarna.mechtech.service.assignment;

import bg.tuvarna.mechtech.model.MechanicProfile;
import bg.tuvarna.mechtech.model.enums.Specialization;
import bg.tuvarna.mechtech.service.dto.MechanicWorkload;

import java.util.List;
import java.util.Optional;

/**
 * Стратегия за избор на механик за поръчка (Strategy pattern).
 * Позволява алгоритъмът за разпределение да се сменя без да се пипа OrderService.
 */
public interface AssignmentStrategy {

    Optional<MechanicProfile> selectMechanic(Specialization required, List<MechanicWorkload> candidates);
}
