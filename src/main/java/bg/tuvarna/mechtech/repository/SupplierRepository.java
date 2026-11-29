package bg.tuvarna.mechtech.repository;

import bg.tuvarna.mechtech.model.Supplier;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SupplierRepository extends JpaRepository<Supplier, Long> {

    boolean existsByNameIgnoreCase(String name);

    List<Supplier> findAllByOrderByNameAsc();
}
