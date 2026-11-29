package bg.tuvarna.mechtech.model;

import jakarta.persistence.*;

@Entity
@Table(name = "car")
public class Car extends BaseEntity {

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id", nullable = false)
    private Customer owner;

    @Column(name = "license_plate", nullable = false, unique = true, length = 15)
    private String licensePlate;

    @Column(unique = true, length = 17)
    private String vin;

    @Column(nullable = false, length = 50)
    private String make;

    @Column(nullable = false, length = 50)
    private String model;

    @Column(name = "production_year")
    private Integer productionYear;

    @Column(name = "engine_type", length = 30)
    private String engineType;

    /** Последен известен пробег - обновява се при всяка нова поръчка. */
    @Column(name = "current_mileage")
    private Integer currentMileage;

    public String getDisplayName() {
        return make + " " + model + " (" + licensePlate + ")";
    }

    public Customer getOwner() { return owner; }
    public void setOwner(Customer owner) { this.owner = owner; }
    public String getLicensePlate() { return licensePlate; }
    public void setLicensePlate(String licensePlate) { this.licensePlate = licensePlate; }
    public String getVin() { return vin; }
    public void setVin(String vin) { this.vin = vin; }
    public String getMake() { return make; }
    public void setMake(String make) { this.make = make; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public Integer getProductionYear() { return productionYear; }
    public void setProductionYear(Integer productionYear) { this.productionYear = productionYear; }
    public String getEngineType() { return engineType; }
    public void setEngineType(String engineType) { this.engineType = engineType; }
    public Integer getCurrentMileage() { return currentMileage; }
    public void setCurrentMileage(Integer currentMileage) { this.currentMileage = currentMileage; }
}
