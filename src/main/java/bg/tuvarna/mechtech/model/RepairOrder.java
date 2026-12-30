package bg.tuvarna.mechtech.model;

import bg.tuvarna.mechtech.model.enums.CarZone;
import bg.tuvarna.mechtech.model.enums.OrderStatus;
import bg.tuvarna.mechtech.model.enums.Priority;
import bg.tuvarna.mechtech.model.enums.Specialization;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Entity
@Table(name = "repair_order")
public class RepairOrder extends BaseEntity {

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "car_id", nullable = false)
    private Car car;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "mechanic_id")
    private MechanicProfile mechanic;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private AppUser createdBy;

    @Column(nullable = false)
    private Integer mileage;

    @Column(name = "problem_description", nullable = false, columnDefinition = "text")
    private String problemDescription;

    @Column(columnDefinition = "text")
    private String diagnosis;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Priority priority = Priority.NORMAL;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status = OrderStatus.NEW;

    @Enumerated(EnumType.STRING)
    @Column(name = "required_specialization", nullable = false, length = 30)
    private Specialization requiredSpecialization = Specialization.GENERAL;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    /** Краен срок - след него поръчката е просрочена. */
    @Column(name = "due_date", nullable = false)
    private LocalDateTime dueDate;

    @Column(name = "started_at")
    private LocalDateTime startedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(name = "delivered_at")
    private LocalDateTime deliveredAt;

    @Column(name = "labor_total", nullable = false, precision = 10, scale = 2)
    private BigDecimal laborTotal = BigDecimal.ZERO;

    @Column(name = "parts_total", nullable = false, precision = 10, scale = 2)
    private BigDecimal partsTotal = BigDecimal.ZERO;

    @Column(name = "total_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    /** Последното предложение на AI асистента (Llama) за диагностика. */
    @Column(name = "ai_suggestion", columnDefinition = "text")
    private String aiSuggestion;

    @Column(name = "ai_suggested_at")
    private LocalDateTime aiSuggestedAt;

    /** Проблемните части за 3D изгледа, със запетаи; null - определят се от описанието, празно - няма. */
    @Column(name = "problem_zones", length = 500)
    private String problemZones;

    /** Случаен код в личния линк, с който собственикът следи ремонта без вход. */
    @Column(name = "track_token", nullable = false, updatable = false, unique = true)
    private UUID trackToken = UUID.randomUUID();

    /** Флаг, за да не пращаме известие за просрочване повече от веднъж. */
    @Column(name = "overdue_notified", nullable = false)
    private boolean overdueNotified = false;

    /** Оптимистично заключване - двама потребители не могат да презапишат промените си. */
    @Version
    private Long version;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("createdAt")
    private List<LaborEntry> laborEntries = new ArrayList<>();

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("issuedAt")
    private List<OrderPart> usedParts = new ArrayList<>();

    /** Преизчислява сумите за труд, части и общо. */
    public void recalculateTotals() {
        laborTotal = laborEntries.stream()
                .map(LaborEntry::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        partsTotal = usedParts.stream()
                .map(OrderPart::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        totalAmount = laborTotal.add(partsTotal);
    }

    public boolean isOverdue() {
        return !status.isFinal() && dueDate != null && LocalDateTime.now().isAfter(dueDate);
    }

    public void addLaborEntry(LaborEntry entry) {
        entry.setOrder(this);
        laborEntries.add(entry);
        recalculateTotals();
    }

    public void addUsedPart(OrderPart part) {
        part.setOrder(this);
        usedParts.add(part);
        recalculateTotals();
    }

    public Car getCar() { return car; }
    public void setCar(Car car) { this.car = car; }
    public MechanicProfile getMechanic() { return mechanic; }
    public void setMechanic(MechanicProfile mechanic) { this.mechanic = mechanic; }
    public AppUser getCreatedBy() { return createdBy; }
    public void setCreatedBy(AppUser createdBy) { this.createdBy = createdBy; }
    public Integer getMileage() { return mileage; }
    public void setMileage(Integer mileage) { this.mileage = mileage; }
    public String getProblemDescription() { return problemDescription; }
    public void setProblemDescription(String problemDescription) { this.problemDescription = problemDescription; }
    public String getDiagnosis() { return diagnosis; }
    public void setDiagnosis(String diagnosis) { this.diagnosis = diagnosis; }
    public Priority getPriority() { return priority; }
    public void setPriority(Priority priority) { this.priority = priority; }
    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }
    public Specialization getRequiredSpecialization() { return requiredSpecialization; }
    public void setRequiredSpecialization(Specialization requiredSpecialization) { this.requiredSpecialization = requiredSpecialization; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getDueDate() { return dueDate; }
    public void setDueDate(LocalDateTime dueDate) { this.dueDate = dueDate; }
    public LocalDateTime getStartedAt() { return startedAt; }
    public void setStartedAt(LocalDateTime startedAt) { this.startedAt = startedAt; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
    public LocalDateTime getDeliveredAt() { return deliveredAt; }
    public void setDeliveredAt(LocalDateTime deliveredAt) { this.deliveredAt = deliveredAt; }
    public BigDecimal getLaborTotal() { return laborTotal; }
    public BigDecimal getPartsTotal() { return partsTotal; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public String getAiSuggestion() { return aiSuggestion; }
    public void setAiSuggestion(String aiSuggestion) { this.aiSuggestion = aiSuggestion; }
    public LocalDateTime getAiSuggestedAt() { return aiSuggestedAt; }
    public void setAiSuggestedAt(LocalDateTime aiSuggestedAt) { this.aiSuggestedAt = aiSuggestedAt; }
    public UUID getTrackToken() { return trackToken; }
    public Set<CarZone> getProblemZones() {
        if (problemZones == null) return null;
        Set<CarZone> zones = EnumSet.noneOf(CarZone.class);
        for (String name : problemZones.split(",")) {
            if (!name.isBlank()) zones.add(CarZone.valueOf(name));
        }
        return zones;
    }
    public void setProblemZones(Collection<CarZone> zones) {
        problemZones = zones == null ? null : zones.stream().map(Enum::name).collect(Collectors.joining(","));
    }
    public boolean isOverdueNotified() { return overdueNotified; }
    public void setOverdueNotified(boolean overdueNotified) { this.overdueNotified = overdueNotified; }
    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }
    public List<LaborEntry> getLaborEntries() { return laborEntries; }
    public List<OrderPart> getUsedParts() { return usedParts; }
}
