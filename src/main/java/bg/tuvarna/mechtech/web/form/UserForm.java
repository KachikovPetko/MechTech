package bg.tuvarna.mechtech.web.form;

import bg.tuvarna.mechtech.model.enums.Role;
import bg.tuvarna.mechtech.model.enums.Specialization;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

/** Форма за създаване на служител (рецепционист или механик). */
public class UserForm {

    @NotBlank(message = "Въведи потребителско име")
    @Size(min = 3, max = 50, message = "Потребителското име трябва да е между 3 и 50 символа")
    @Pattern(regexp = "^[a-zA-Z0-9._-]+$", message = "Само латински букви, цифри, точка, тире и долна черта")
    private String username;

    @NotBlank(message = "Въведи парола")
    @Size(min = 6, max = 100, message = "Паролата трябва да е поне 6 символа")
    private String password;

    @NotBlank(message = "Въведи име")
    @Size(max = 100)
    private String fullName;

    @Email(message = "Невалиден имейл")
    @Size(max = 100)
    private String email;

    @Size(max = 30)
    private String phone;

    @NotNull(message = "Избери роля")
    private Role role;

    // само за механици
    private Specialization specialization;

    @DecimalMin(value = "0.0", message = "Ставката не може да е отрицателна")
    private BigDecimal hourlyRate;

    @Min(value = 1, message = "Капацитетът трябва да е поне 1")
    @Max(value = 20, message = "Капацитетът е максимум 20")
    private Integer maxActiveOrders = 3;

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public Specialization getSpecialization() { return specialization; }
    public void setSpecialization(Specialization specialization) { this.specialization = specialization; }
    public BigDecimal getHourlyRate() { return hourlyRate; }
    public void setHourlyRate(BigDecimal hourlyRate) { this.hourlyRate = hourlyRate; }
    public Integer getMaxActiveOrders() { return maxActiveOrders; }
    public void setMaxActiveOrders(Integer maxActiveOrders) { this.maxActiveOrders = maxActiveOrders; }
}
