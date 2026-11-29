package bg.tuvarna.mechtech.web.form;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class CustomerForm {

    @NotBlank(message = "Въведи име")
    @Size(max = 50)
    private String firstName;

    @NotBlank(message = "Въведи фамилия")
    @Size(max = 50)
    private String lastName;

    @NotBlank(message = "Въведи телефон")
    @Pattern(regexp = "^[+0-9 ()-]{6,30}$", message = "Невалиден телефонен номер")
    private String phone;

    @Email(message = "Невалиден имейл")
    @Size(max = 100)
    private String email;

    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }
    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
}
