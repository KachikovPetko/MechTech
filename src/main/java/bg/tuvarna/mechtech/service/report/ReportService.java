package bg.tuvarna.mechtech.service.report;

import bg.tuvarna.mechtech.model.MechanicProfile;
import bg.tuvarna.mechtech.model.Part;
import bg.tuvarna.mechtech.model.RepairOrder;
import bg.tuvarna.mechtech.model.enums.OrderStatus;
import bg.tuvarna.mechtech.repository.MechanicProfileRepository;
import bg.tuvarna.mechtech.repository.PartRepository;
import bg.tuvarna.mechtech.repository.RepairOrderRepository;
import bg.tuvarna.mechtech.service.report.ReportDtos.*;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Справки по произволен период. */
@Service
@Transactional(readOnly = true)
public class ReportService {

    private static final List<OrderStatus> FINISHED = List.of(OrderStatus.COMPLETED, OrderStatus.DELIVERED);

    private final EntityManager em;
    private final PartRepository partRepository;
    private final MechanicProfileRepository mechanicRepository;
    private final RepairOrderRepository orderRepository;

    public ReportService(EntityManager em, PartRepository partRepository,
                         MechanicProfileRepository mechanicRepository, RepairOrderRepository orderRepository) {
        this.em = em;
        this.partRepository = partRepository;
        this.mechanicRepository = mechanicRepository;
        this.orderRepository = orderRepository;
    }

    // ---------------------------------------------------------- поръчки по статус

    /** Брой поръчки по статус, приети в периода. */
    public List<StatusCount> ordersByStatus(Period period) {
        List<StatusCount> rows = em.createQuery("""
                        select new bg.tuvarna.mechtech.service.report.ReportDtos$StatusCount(o.status, count(o))
                        from RepairOrder o
                        where o.createdAt >= :from and o.createdAt < :to
                        group by o.status
                        """, StatusCount.class)
                .setParameter("from", start(period))
                .setParameter("to", end(period))
                .getResultList();
        // всички статуси, дори тези с 0 поръчки, в реда на enum-а
        Map<OrderStatus, Long> byStatus = rows.stream().collect(Collectors.toMap(StatusCount::status, StatusCount::count));
        return Arrays.stream(OrderStatus.values())
                .map(s -> new StatusCount(s, byStatus.getOrDefault(s, 0L)))
                .toList();
    }

    // ---------------------------------------------------------- части

    public List<PartConsumption> partConsumption(Period period) {
        return em.createQuery("""
                        select new bg.tuvarna.mechtech.service.report.ReportDtos$PartConsumption(
                            p.id, p.partNumber, p.name, sum(op.quantity), sum(op.unitPrice * op.quantity))
                        from OrderPart op join op.part p
                        where op.issuedAt >= :from and op.issuedAt < :to
                        group by p.id, p.partNumber, p.name
                        order by sum(op.quantity) desc
                        """, PartConsumption.class)
                .setParameter("from", start(period))
                .setParameter("to", end(period))
                .getResultList();
    }

    public List<PartReceived> partsReceived(Period period) {
        return em.createQuery("""
                        select new bg.tuvarna.mechtech.service.report.ReportDtos$PartReceived(
                            p.id, p.partNumber, p.name, sum(d.quantity), sum(d.unitCost * d.quantity))
                        from PartDelivery d join d.part p
                        where d.deliveredAt >= :from and d.deliveredAt < :to
                        group by p.id, p.partNumber, p.name
                        order by p.name
                        """, PartReceived.class)
                .setParameter("from", start(period))
                .setParameter("to", end(period))
                .getResultList();
    }

    /** Наличност на всички части + колко са доставени и изписани в периода. */
    public List<PartStockRow> stockMovement(Period period) {
        Map<Long, Long> consumed = partConsumption(period).stream()
                .collect(Collectors.toMap(PartConsumption::partId, PartConsumption::quantity));
        Map<Long, Long> received = partsReceived(period).stream()
                .collect(Collectors.toMap(PartReceived::partId, PartReceived::quantity));
        List<PartStockRow> rows = new ArrayList<>();
        for (Part p : partRepository.findAllByOrderByNameAsc()) {
            rows.add(new PartStockRow(p.getId(), p.getPartNumber(), p.getName(), p.getQuantityInStock(),
                    p.getMinQuantity(), received.getOrDefault(p.getId(), 0L), consumed.getOrDefault(p.getId(), 0L)));
        }
        return rows;
    }

    // ---------------------------------------------------------- приходи

    /** Приключените в периода поръчки (по дата на приключване). */
    private List<RepairOrder> finishedOrders(Period period) {
        return em.createQuery("""
                        select o from RepairOrder o
                        where o.status in :statuses and o.completedAt >= :from and o.completedAt < :to
                        order by o.completedAt
                        """, RepairOrder.class)
                .setParameter("statuses", FINISHED)
                .setParameter("from", start(period))
                .setParameter("to", end(period))
                .getResultList();
    }

    public RevenueSummary revenue(Period period) {
        List<RepairOrder> orders = finishedOrders(period);
        BigDecimal labor = sum(orders, RepairOrder::getLaborTotal);
        BigDecimal parts = sum(orders, RepairOrder::getPartsTotal);
        return new RevenueSummary(orders.size(), labor, parts, labor.add(parts));
    }

    public List<DailyRevenue> dailyRevenue(Period period) {
        Map<LocalDate, List<RepairOrder>> byDay = finishedOrders(period).stream()
                .collect(Collectors.groupingBy(o -> o.getCompletedAt().toLocalDate(), TreeMap::new, Collectors.toList()));
        List<DailyRevenue> result = new ArrayList<>();
        byDay.forEach((day, list) -> {
            BigDecimal labor = sum(list, RepairOrder::getLaborTotal);
            BigDecimal parts = sum(list, RepairOrder::getPartsTotal);
            result.add(new DailyRevenue(day, labor, parts, labor.add(parts)));
        });
        return result;
    }

    // ---------------------------------------------------------- механици

    /**
     * Натовареност на механиците: приключени поръчки и отработени часове в периода
     * + колко активни поръчки имат в момента.
     */
    public List<MechanicLoad> mechanicLoad(Period period) {
        Map<Long, Object[]> hours = new HashMap<>();
        List<Object[]> laborRows = em.createQuery("""
                        select l.mechanic.id, sum(l.hours), sum(l.hours * l.hourlyRate)
                        from LaborEntry l
                        where l.createdAt >= :from and l.createdAt < :to and l.mechanic is not null
                        group by l.mechanic.id
                        """, Object[].class)
                .setParameter("from", start(period))
                .setParameter("to", end(period))
                .getResultList();
        laborRows.forEach(r -> hours.put((Long) r[0], r));

        Map<Long, Long> completed = new HashMap<>();
        em.createQuery("""
                        select o.mechanic.id, count(o) from RepairOrder o
                        where o.status in :statuses and o.completedAt >= :from and o.completedAt < :to
                          and o.mechanic is not null
                        group by o.mechanic.id
                        """, Object[].class)
                .setParameter("statuses", FINISHED)
                .setParameter("from", start(period))
                .setParameter("to", end(period))
                .getResultList()
                .forEach(r -> completed.put((Long) r[0], (Long) r[1]));

        List<MechanicLoad> result = new ArrayList<>();
        for (MechanicProfile m : mechanicRepository.findAllActive()) {
            Object[] h = hours.get(m.getId());
            BigDecimal workedHours = h != null ? (BigDecimal) h[1] : BigDecimal.ZERO;
            BigDecimal laborRevenue = h != null ? ((BigDecimal) h[2]).setScale(2, java.math.RoundingMode.HALF_UP) : BigDecimal.ZERO;
            long active = orderRepository.countByMechanicIdAndStatusIn(m.getId(), OrderStatus.active());
            result.add(new MechanicLoad(m.getId(), m.getUser().getFullName(), m.getSpecialization(),
                    completed.getOrDefault(m.getId(), 0L), workedHours, laborRevenue, active, m.getMaxActiveOrders()));
        }
        result.sort(Comparator.comparing(MechanicLoad::hours).reversed());
        return result;
    }

    // ---------------------------------------------------------- табло

    public long countByStatus(OrderStatus status) {
        return orderRepository.countByStatus(status);
    }

    public long overdueCount() {
        return em.createQuery("""
                        select count(o) from RepairOrder o
                        where o.status in :active and o.dueDate < :now
                        """, Long.class)
                .setParameter("active", List.of(OrderStatus.NEW, OrderStatus.ASSIGNED, OrderStatus.IN_PROGRESS,
                        OrderStatus.WAITING_PARTS))
                .setParameter("now", LocalDateTime.now())
                .getSingleResult();
    }

    public long lowStockCount() {
        return partRepository.findLowStock().size();
    }

    // ---------------------------------------------------------- помощни

    private static LocalDateTime start(Period p) {
        return p.from().atStartOfDay();
    }

    private static LocalDateTime end(Period p) {
        return p.to().plusDays(1).atStartOfDay();
    }

    private static BigDecimal sum(List<RepairOrder> orders, Function<RepairOrder, BigDecimal> field) {
        return orders.stream().map(field).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
