package bg.tuvarna.mechtech.web.form;

import bg.tuvarna.mechtech.model.enums.Priority;
import bg.tuvarna.mechtech.model.enums.Specialization;
import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

/** Форма за нова ремонтна поръчка. */
public class OrderForm {

    @NotNull(message = "Избери автомобил")
    private Long carId;

    @NotNull(message = "Въведи пробег")
    @PositiveOrZero(message = "Пробегът не може да е отрицателен")
    private Integer mileage;

    @NotBlank(message = "Опиши проблема")
    @Size(max = 4000)
    private String problemDescription;

    @NotNull(message = "Избери приоритет")
    private Priority priority = Priority.NORMAL;

    @NotNull(message = "Избери нужната специализация")
    private Specialization requiredSpecialization = Specialization.GENERAL;

    /** Ако е празно - сметва се автоматично според приоритета. */
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime dueDate;

    private boolean autoAssign = true;

    public Long getCarId() { return carId; }
    public void setCarId(Long carId) { this.carId = carId; }
    public Integer getMileage() { return mileage; }
    public void setMileage(Integer mileage) { this.mileage = mileage; }
    public String getProblemDescription() { return problemDescription; }
    public void setProblemDescription(String problemDescription) { this.problemDescription = problemDescription; }
    public Priority getPriority() { return priority; }
    public void setPriority(Priority priority) { this.priority = priority; }
    public Specialization getRequiredSpecialization() { return requiredSpecialization; }
    public void setRequiredSpecialization(Specialization requiredSpecialization) { this.requiredSpecialization = requiredSpecialization; }
    public LocalDateTime getDueDate() { return dueDate; }
    public void setDueDate(LocalDateTime dueDate) { this.dueDate = dueDate; }
    public boolean isAutoAssign() { return autoAssign; }
    public void setAutoAssign(boolean autoAssign) { this.autoAssign = autoAssign; }
}
