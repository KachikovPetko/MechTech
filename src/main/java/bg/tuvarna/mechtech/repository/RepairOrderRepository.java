package bg.tuvarna.mechtech.repository;

import bg.tuvarna.mechtech.model.RepairOrder;
import bg.tuvarna.mechtech.model.enums.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface RepairOrderRepository extends JpaRepository<RepairOrder, Long> {

    long countByMechanicIdAndStatusIn(Long mechanicId, Collection<OrderStatus> statuses);

    List<RepairOrder> findByCarIdOrderByCreatedAtDesc(Long carId);

    @Query("""
            select o from RepairOrder o join fetch o.car c join fetch c.owner
            left join fetch o.mechanic m left join fetch m.user
            where o.mechanic.id = :mechanicId and o.status in :statuses
            order by o.dueDate
            """)
    List<RepairOrder> findByMechanicAndStatuses(Long mechanicId, Collection<OrderStatus> statuses);

    @Query("""
            select o from RepairOrder o join fetch o.car c join fetch c.owner
            left join fetch o.mechanic m left join fetch m.user
            order by o.createdAt desc
            """)
    List<RepairOrder> findAllWithDetails();

    /** Поръчки, които още се работят, но крайният им срок е минал. */
    @Query("""
            select o from RepairOrder o
            where o.status not in (bg.tuvarna.mechtech.model.enums.OrderStatus.COMPLETED,
                                   bg.tuvarna.mechtech.model.enums.OrderStatus.DELIVERED,
                                   bg.tuvarna.mechtech.model.enums.OrderStatus.CANCELLED)
              and o.dueDate < :now
              and o.overdueNotified = false
            """)
    List<RepairOrder> findNewlyOverdue(LocalDateTime now);
}
