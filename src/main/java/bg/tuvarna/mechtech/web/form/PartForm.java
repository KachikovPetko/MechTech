package bg.tuvarna.mechtech.web.form;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public class PartForm {

    @NotBlank(message = "Въведи каталожен номер")
    @Size(max = 50)
    private String partNumber;

    @NotBlank(message = "Въведи наименование")
    @Size(max = 150)
    private String name;

    @Size(max = 80)
    private String manufacturer;

    @NotNull(message = "Въведи продажна цена")
    @DecimalMin(value = "0.0", message = "Цената не може да е отрицателна")
    private BigDecimal unitPrice;

    @NotNull(message = "Въведи минимална наличност")
    @PositiveOrZero(message = "Не може да е отрицателна")
    private Integer minQuantity = 2;

    public String getPartNumber() { return partNumber; }
    public void setPartNumber(String partNumber) { this.partNumber = partNumber; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getManufacturer() { return manufacturer; }
    public void setManufacturer(String manufacturer) { this.manufacturer = manufacturer; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
    public Integer getMinQuantity() { return minQuantity; }
    public void setMinQuantity(Integer minQuantity) { this.minQuantity = minQuantity; }
}
