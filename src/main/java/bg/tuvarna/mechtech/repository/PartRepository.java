package bg.tuvarna.mechtech.repository;

import bg.tuvarna.mechtech.model.Part;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface PartRepository extends JpaRepository<Part, Long> {

    Optional<Part> findByPartNumberIgnoreCase(String partNumber);

    boolean existsByPartNumberIgnoreCase(String partNumber);

    List<Part> findAllByOrderByNameAsc();

    @Query("select p from Part p where p.quantityInStock <= p.minQuantity order by p.name")
    List<Part> findLowStock();

    @Query("""
            select p from Part p
            where lower(p.name) like lower(concat('%', :q, '%'))
               or lower(p.partNumber) like lower(concat('%', :q, '%'))
            order by p.name
            """)
    List<Part> search(String q);
}
