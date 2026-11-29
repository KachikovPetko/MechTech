package bg.tuvarna.mechtech.model;

import bg.tuvarna.mechtech.model.enums.Specialization;
import jakarta.persistence.*;

import java.math.BigDecimal;

/**
 * Профил на механик - специализация, часова ставка и капацитет
 * (колко поръчки може да работи едновременно).
 */
@Entity
@Table(name = "mechanic_profile")
public class MechanicProfile extends BaseEntity {

    @OneToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private AppUser user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Specialization specialization;

    @Column(name = "hourly_rate", nullable = false, precision = 10, scale = 2)
    private BigDecimal hourlyRate;

    @Column(name = "max_active_orders", nullable = false)
    private int maxActiveOrders = 3;

    @Column(nullable = false)
    private boolean available = true;

    public AppUser getUser() { return user; }
    public void setUser(AppUser user) { this.user = user; }
    public Specialization getSpecialization() { return specialization; }
    public void setSpecialization(Specialization specialization) { this.specialization = specialization; }
    public BigDecimal getHourlyRate() { return hourlyRate; }
    public void setHourlyRate(BigDecimal hourlyRate) { this.hourlyRate = hourlyRate; }
    public int getMaxActiveOrders() { return maxActiveOrders; }
    public void setMaxActiveOrders(int maxActiveOrders) { this.maxActiveOrders = maxActiveOrders; }
    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }
}
