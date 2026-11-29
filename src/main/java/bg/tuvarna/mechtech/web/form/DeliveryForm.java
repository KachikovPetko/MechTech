package bg.tuvarna.mechtech.web.form;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/** Приемане на части от доставчик. */
public class DeliveryForm {

    @NotNull(message = "Избери доставчик")
    private Long supplierId;

    @NotNull(message = "Избери част")
    private Long partId;

    @NotNull(message = "Въведи количество")
    @Min(value = 1, message = "Количеството трябва да е поне 1")
    private Integer quantity;

    @NotNull(message = "Въведи доставна цена")
    @DecimalMin(value = "0.0", message = "Цената не може да е отрицателна")
    private BigDecimal unitCost;

    public Long getSupplierId() { return supplierId; }
    public void setSupplierId(Long supplierId) { this.supplierId = supplierId; }
    public Long getPartId() { return partId; }
    public void setPartId(Long partId) { this.partId = partId; }
    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
    public BigDecimal getUnitCost() { return unitCost; }
    public void setUnitCost(BigDecimal unitCost) { this.unitCost = unitCost; }
}
