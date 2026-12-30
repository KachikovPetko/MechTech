package bg.tuvarna.mechtech.web.form;

import bg.tuvarna.mechtech.model.enums.BodyStyle;
import jakarta.validation.constraints.*;

public class CarForm {

    @NotBlank(message = "Въведи регистрационен номер")
    @Size(max = 15)
    private String licensePlate;

    @Pattern(regexp = "^$|^[A-HJ-NPR-Za-hj-npr-z0-9]{17}$", message = "VIN номерът трябва да е 17 символа (без I, O, Q)")
    private String vin;

    @NotBlank(message = "Въведи марка")
    @Size(max = 50)
    private String make;

    @NotBlank(message = "Въведи модел")
    @Size(max = 50)
    private String model;

    @Min(value = 1950, message = "Годината трябва да е след 1950")
    @Max(value = 2100, message = "Невалидна година")
    private Integer productionYear;

    @Size(max = 30)
    private String engineType;

    @PositiveOrZero(message = "Пробегът не може да е отрицателен")
    private Integer currentMileage;

    /** Празно - познава се по марката и модела. */
    private BodyStyle bodyStyle;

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
    public BodyStyle getBodyStyle() { return bodyStyle; }
    public void setBodyStyle(BodyStyle bodyStyle) { this.bodyStyle = bodyStyle; }
    public Integer getCurrentMileage() { return currentMileage; }
    public void setCurrentMileage(Integer currentMileage) { this.currentMileage = currentMileage; }
}
