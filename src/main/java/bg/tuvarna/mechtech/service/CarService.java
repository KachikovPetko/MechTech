package bg.tuvarna.mechtech.service;

import bg.tuvarna.mechtech.exception.BusinessException;
import bg.tuvarna.mechtech.exception.NotFoundException;
import bg.tuvarna.mechtech.model.Car;
import bg.tuvarna.mechtech.model.Customer;
import bg.tuvarna.mechtech.repository.CarRepository;
import bg.tuvarna.mechtech.web.form.CarForm;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class CarService {

    private final CarRepository carRepository;
    private final CustomerService customerService;
    private final EventLogService eventLog;

    public CarService(CarRepository carRepository, CustomerService customerService, EventLogService eventLog) {
        this.carRepository = carRepository;
        this.customerService = customerService;
        this.eventLog = eventLog;
    }

    @Transactional(readOnly = true)
    public List<Car> search(String query) {
        if (query == null || query.isBlank()) {
            return carRepository.findAllWithOwner();
        }
        return carRepository.search(query.trim());
    }

    @Transactional(readOnly = true)
    public Car findById(Long id) {
        Car car = carRepository.findById(id).orElseThrow(() -> new NotFoundException("Автомобил", id));
        car.getOwner().getFullName(); // зарежда собственика
        return car;
    }

    @Transactional
    public Car create(Long customerId, CarForm form) {
        Customer owner = customerService.findById(customerId);
        String plate = normalizePlate(form.getLicensePlate());
        if (carRepository.existsByLicensePlateIgnoreCase(plate)) {
            throw new BusinessException("Вече има автомобил с номер " + plate);
        }
        String vin = normalizeVin(form.getVin());
        if (vin != null && carRepository.existsByVinIgnoreCase(vin)) {
            throw new BusinessException("Вече има автомобил с VIN " + vin);
        }
        Car car = new Car();
        car.setOwner(owner);
        apply(car, form, plate, vin);
        carRepository.save(car);
        eventLog.log("CAR_REGISTERED", plate + " -> клиент #" + customerId);
        return car;
    }

    @Transactional
    public Car update(Long id, CarForm form) {
        Car car = findById(id);
        String plate = normalizePlate(form.getLicensePlate());
        carRepository.findByLicensePlateIgnoreCase(plate)
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new BusinessException("Вече има автомобил с номер " + plate);
                });
        String vin = normalizeVin(form.getVin());
        if (vin != null && !vin.equalsIgnoreCase(car.getVin()) && carRepository.existsByVinIgnoreCase(vin)) {
            throw new BusinessException("Вече има автомобил с VIN " + vin);
        }
        apply(car, form, plate, vin);
        eventLog.log("CAR_UPDATED", plate);
        return car;
    }

    public CarForm toForm(Car car) {
        CarForm form = new CarForm();
        form.setLicensePlate(car.getLicensePlate());
        form.setVin(car.getVin());
        form.setMake(car.getMake());
        form.setModel(car.getModel());
        form.setProductionYear(car.getProductionYear());
        form.setEngineType(car.getEngineType());
        form.setCurrentMileage(car.getCurrentMileage());
        form.setBodyStyle(car.getBodyStyle());
        return form;
    }

    /** "в 1234 ав" -> "В1234АВ" - номерата се пазят без интервали и с главни букви. */
    public static String normalizePlate(String plate) {
        return plate == null ? null : plate.replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
    }

    private static String normalizeVin(String vin) {
        return vin == null || vin.isBlank() ? null : vin.trim().toUpperCase(Locale.ROOT);
    }

    private void apply(Car car, CarForm form, String plate, String vin) {
        car.setLicensePlate(plate);
        car.setVin(vin);
        car.setMake(form.getMake().trim());
        car.setModel(form.getModel().trim());
        car.setProductionYear(form.getProductionYear());
        car.setEngineType(form.getEngineType() == null || form.getEngineType().isBlank() ? null : form.getEngineType().trim());
        car.setCurrentMileage(form.getCurrentMileage());
        car.setBodyStyle(form.getBodyStyle());
    }
}
