package bg.tuvarna.mechtech.repository;

import bg.tuvarna.mechtech.model.RepairOrder;
import bg.tuvarna.mechtech.model.enums.OrderStatus;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RepairOrderRepository extends JpaRepository<RepairOrder, Long>, JpaSpecificationExecutor<RepairOrder> {

    long countByMechanicIdAndStatusIn(Long mechanicId, Collection<OrderStatus> statuses);

    long countByStatus(OrderStatus status);

    /** Търсене по филтър - зарежда наведнъж колата, собственика и механика. */
    @Override
    @EntityGraph(attributePaths = {"car", "car.owner", "mechanic", "mechanic.user"})
    List<RepairOrder> findAll(Specification<RepairOrder> spec, Sort sort);

    @Query("""
            select o from RepairOrder o join fetch o.car c join fetch c.owner
            left join fetch o.mechanic m left join fetch m.user
            left join fetch o.createdBy
            where o.id = :id
            """)
    Optional<RepairOrder> findDetailsById(Long id);

    @Query("select o from RepairOrder o join fetch o.car where o.trackToken = :token")
    Optional<RepairOrder> findByTrackToken(UUID token);

    /** Всички незавършени поръчки, най-спешните по срок са първи. */
    @Query("""
            select o from RepairOrder o join fetch o.car c join fetch c.owner
            left join fetch o.mechanic m left join fetch m.user
            where o.status in :statuses
            order by o.dueDate
            """)
    List<RepairOrder> findByStatuses(Collection<OrderStatus> statuses);

    @Query("""
            select o from RepairOrder o join fetch o.car c join fetch c.owner
            left join fetch o.mechanic m left join fetch m.user
            where c.id = :carId
            order by o.createdAt desc
            """)
    List<RepairOrder> findHistoryForCar(Long carId);

    @Query("""
            select o from RepairOrder o join fetch o.car c join fetch c.owner
            left join fetch o.mechanic m left join fetch m.user
            where m.id = :mechanicId and o.status in :statuses
            order by o.dueDate
            """)
    List<RepairOrder> findByMechanicAndStatuses(Long mechanicId, Collection<OrderStatus> statuses);

    /** Поръчки, които още се работят, но крайният им срок е минал и още не е пратено известие. */
    @Query("""
            select o from RepairOrder o join fetch o.car
            where o.status not in (bg.tuvarna.mechtech.model.enums.OrderStatus.COMPLETED,
                                   bg.tuvarna.mechtech.model.enums.OrderStatus.DELIVERED,
                                   bg.tuvarna.mechtech.model.enums.OrderStatus.CANCELLED)
              and o.dueDate < :now
              and o.overdueNotified = false
            """)
    List<RepairOrder> findNewlyOverdue(LocalDateTime now);
}
