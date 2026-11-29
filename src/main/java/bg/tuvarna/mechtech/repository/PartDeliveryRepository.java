package bg.tuvarna.mechtech.repository;

import bg.tuvarna.mechtech.model.PartDelivery;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;

public interface PartDeliveryRepository extends JpaRepository<PartDelivery, Long> {

    @Query("""
            select d from PartDelivery d join fetch d.part join fetch d.supplier
            where d.deliveredAt between :from and :to
            order by d.deliveredAt desc
            """)
    List<PartDelivery> findInPeriod(LocalDateTime from, LocalDateTime to);
}
