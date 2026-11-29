package bg.tuvarna.mechtech.model;

import jakarta.persistence.*;

import java.math.BigDecimal;

/** Резервна част в склада. */
@Entity
@Table(name = "part")
public class Part extends BaseEntity {

    @Column(name = "part_number", nullable = false, unique = true, length = 50)
    private String partNumber;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(length = 80)
    private String manufacturer;

    /** Продажна цена към клиента. */
    @Column(name = "unit_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice;

    @Column(name = "quantity_in_stock", nullable = false)
    private int quantityInStock;

    /** Минимална наличност - под нея се пуска известие. */
    @Column(name = "min_quantity", nullable = false)
    private int minQuantity;

    @Version
    private Long version;

    public boolean isLowStock() {
        return quantityInStock <= minQuantity;
    }

    public String getPartNumber() { return partNumber; }
    public void setPartNumber(String partNumber) { this.partNumber = partNumber; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getManufacturer() { return manufacturer; }
    public void setManufacturer(String manufacturer) { this.manufacturer = manufacturer; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
    public int getQuantityInStock() { return quantityInStock; }
    public void setQuantityInStock(int quantityInStock) { this.quantityInStock = quantityInStock; }
    public int getMinQuantity() { return minQuantity; }
    public void setMinQuantity(int minQuantity) { this.minQuantity = minQuantity; }
    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }
}
