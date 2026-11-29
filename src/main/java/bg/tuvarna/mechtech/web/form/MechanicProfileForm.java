package bg.tuvarna.mechtech.web.form;

import bg.tuvarna.mechtech.model.enums.Specialization;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public class MechanicProfileForm {

    @NotNull(message = "Избери специализация")
    private Specialization specialization;

    @NotNull(message = "Въведи часова ставка")
    @DecimalMin(value = "0.0", message = "Ставката не може да е отрицателна")
    private BigDecimal hourlyRate;

    @NotNull
    @Min(value = 1, message = "Капацитетът трябва да е поне 1")
    @Max(value = 20, message = "Капацитетът е максимум 20")
    private Integer maxActiveOrders;

    private boolean available = true;

    public Specialization getSpecialization() { return specialization; }
    public void setSpecialization(Specialization specialization) { this.specialization = specialization; }
    public BigDecimal getHourlyRate() { return hourlyRate; }
    public void setHourlyRate(BigDecimal hourlyRate) { this.hourlyRate = hourlyRate; }
    public Integer getMaxActiveOrders() { return maxActiveOrders; }
    public void setMaxActiveOrders(Integer maxActiveOrders) { this.maxActiveOrders = maxActiveOrders; }
    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }
}
