package bg.tuvarna.mechtech.repository;

import bg.tuvarna.mechtech.model.LaborEntry;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LaborEntryRepository extends JpaRepository<LaborEntry, Long> {
}
