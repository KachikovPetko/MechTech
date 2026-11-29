package bg.tuvarna.mechtech.web.form;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class SupplierForm {

    @NotBlank(message = "Въведи име на доставчика")
    @Size(max = 100)
    private String name;

    @Size(max = 30)
    private String phone;

    @Email(message = "Невалиден имейл")
    @Size(max = 100)
    private String email;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
}
