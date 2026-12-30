package bg.tuvarna.mechtech.config;

import bg.tuvarna.mechtech.model.*;
import bg.tuvarna.mechtech.model.enums.*;
import bg.tuvarna.mechtech.repository.CustomerRepository;
import bg.tuvarna.mechtech.service.*;
import bg.tuvarna.mechtech.web.form.*;
import jakarta.persistence.EntityManager;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.List;

/**
 * Демо данни за онлайн версията и за защитата - служители, клиенти, коли, склад и поръчки
 * в различни статуси. Пуска се само при app.demo-data=true и само ако още няма клиенти.
 */
@Component
@Order(2)
@ConditionalOnProperty(name = "app.demo-data", havingValue = "true")
public class DemoDataSeeder implements ApplicationRunner {

    private static final Logger log = LogManager.getLogger(DemoDataSeeder.class);

    private final CustomerRepository customerRepository;
    private final UserService userService;
    private final CustomerService customerService;
    private final CarService carService;
    private final InventoryService inventory;
    private final OrderService orderService;
    private final OrderWorkService workService;
    private final JdbcTemplate jdbc;
    private final TransactionTemplate tx;
    private final EntityManager em;
    private final String demoPassword;

    public DemoDataSeeder(CustomerRepository customerRepository, UserService userService,
                          CustomerService customerService, CarService carService, InventoryService inventory,
                          OrderService orderService, OrderWorkService workService, JdbcTemplate jdbc,
                          TransactionTemplate tx, EntityManager em,
                          @Value("${app.demo-password:demo123}") String demoPassword) {
        this.tx = tx;
        this.em = em;
        this.customerRepository = customerRepository;
        this.userService = userService;
        this.customerService = customerService;
        this.carService = carService;
        this.inventory = inventory;
        this.orderService = orderService;
        this.workService = workService;
        this.jdbc = jdbc;
        this.demoPassword = demoPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (customerRepository.count() > 0) {
            return;
        }
        log.info("Зареждам демо данни...");
        try {
            // всичко в една транзакция - ако нещо се счупи, базата остава празна
            tx.executeWithoutResult(status -> seed());
            log.info("Демо данните са заредени. Вход: reception / ivan / georgi с парола от DEMO_PASSWORD");
        } catch (RuntimeException ex) {
            // демо данните не са задължителни - приложението продължава да работи
            log.error("Демо данните не можаха да се заредят: {}", ex.getMessage(), ex);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private void loginAs(String username, Role role) {
        SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                username, "n/a", List.of(new SimpleGrantedAuthority("ROLE_" + role.name()))));
    }

    private void seed() {
        loginAs("admin", Role.ADMIN);
        staff("reception", "Мария Иванова", Role.RECEPTIONIST, null, null);
        staff("ivan", "Иван Петров", Role.MECHANIC, Specialization.BRAKES, "23");
        staff("georgi", "Георги Димитров", Role.MECHANIC, Specialization.ENGINE, "28");
        staff("stoyan", "Стоян Колев", Role.MECHANIC, Specialization.ELECTRICAL, "26");
        staff("dimitar", "Димитър Николов", Role.MECHANIC, Specialization.GENERAL, "20");

        loginAs("reception", Role.RECEPTIONIST);
        Supplier inter = supplier("Интер Карс Варна", "052 600 600");
        Supplier auto = supplier("Ауто Партс ООД", "0888 111 222");

        Part pads = part("BP-1001", "Спирачни накладки предни", "Bosch", "43.70", 2);
        Part discs = part("BD-2001", "Спирачни дискове предни (к-т)", "Brembo", "92.00", 1);
        Part oilFilter = part("OF-3001", "Маслен филтър", "Mann", "9.70", 3);
        Part oil = part("EO-3002", "Двигателно масло 5W-30 (5 л)", "Castrol", "45.50", 2);
        Part plugs = part("SP-4001", "Запалителна свещ", "NGK", "7.40", 4);
        Part battery = part("BT-5001", "Акумулатор 74Ah", "Varta", "125.00", 1);
        Part bulb = part("LB-5002", "Крушка H7", "Philips", "6.10", 4);
        Part shock = part("SA-6001", "Амортисьор преден", "Sachs", "69.00", 1);
        Part cabin = part("CF-7001", "Филтър купе", "Mann", "12.30", 2);

        deliver(inter, pads, 6, "26.60");
        deliver(inter, discs, 2, "56.20");
        deliver(auto, oilFilter, 10, "4.90");
        deliver(auto, oil, 6, "28.10");
        deliver(inter, plugs, 12, "3.60");
        deliver(auto, battery, 2, "87.00");
        deliver(auto, bulb, 10, "2.60");
        deliver(inter, shock, 2, "40.90");
        deliver(auto, cabin, 1, "6.10");

        Car golf = car(customer("Петър", "Стоянов", "0888 123 456"), "В 1234 АВ", "Volkswagen", "Golf 6", 2010, "1.6 TDI", 200_000);
        Car octavia = car(customer("Елена", "Георгиева", "0899 765 432"), "В 5678 ВН", "Skoda", "Octavia", 2016, "1.4 TSI", 145_000);
        Customer nikolay = customer("Николай", "Тодоров", "0877 555 010");
        Car corolla = car(nikolay, "В 9012 КМ", "Toyota", "Corolla", 2019, "1.8 Hybrid", 88_000);
        Car astra = car(nikolay, "В 3456 ТТ", "Opel", "Astra H", 2008, "1.6 бензин", 265_000);

        // приключена и предадена преди 10 дни
        RepairOrder o1 = order(golf, 205_000, "Скърцат предните спирачки при спиране", Priority.HIGH, Specialization.BRAKES);
        work(o1, "ivan", "Износени предни накладки, дисковете са в норма",
                "Смяна на предни накладки", "1.5", pads, 1);
        finish(o1, true, 10);

        // приключена преди 3 дни - чака клиента
        RepairOrder o2 = order(octavia, 145_000, "Годишно обслужване - масло и филтри", Priority.LOW, Specialization.GENERAL);
        work(o2, "dimitar", "Планово обслужване", "Смяна на масло и маслен филтър", "1", oil, 1);
        workService.issuePart(o2.getId(), oilFilter.getId(), 1);
        workService.issuePart(o2.getId(), cabin.getId(), 1);
        finish(o2, false, 3);

        // в ремонт
        RepairOrder o3 = order(corolla, 88_000, "Колата не пали сутрин, стартерът цъка", Priority.URGENT, Specialization.ELECTRICAL);
        loginAs("stoyan", Role.MECHANIC);
        workService.saveDiagnosis(o3.getId(), "Акумулаторът не държи заряд - тест на натоварване под нормата");
        loginAs("reception", Role.RECEPTIONIST);

        // разпределена, още не е започната
        order(astra, 265_000, "Двигателят работи неравномерно и свети check engine", Priority.HIGH, Specialization.ENGINE);

        // нова, просрочена (за известията)
        RepairOrder o5 = order(golf, 211_000, "Трака отпред на неравности", Priority.NORMAL, Specialization.SUSPENSION);
        em.flush();
        jdbc.update("update repair_order set due_date = now() - interval '1 day', created_at = now() - interval '6 days' where id = ?",
                o5.getId());
    }

    private void staff(String username, String name, Role role, Specialization spec, String rate) {
        UserForm f = new UserForm();
        f.setUsername(username);
        f.setPassword(demoPassword);
        f.setFullName(name);
        f.setRole(role);
        f.setSpecialization(spec);
        f.setHourlyRate(rate == null ? null : new BigDecimal(rate));
        f.setMaxActiveOrders(3);
        userService.createStaff(f);
    }

    private Supplier supplier(String name, String phone) {
        SupplierForm f = new SupplierForm();
        f.setName(name);
        f.setPhone(phone);
        return inventory.createSupplier(f);
    }

    private Part part(String number, String name, String manufacturer, String price, int min) {
        PartForm f = new PartForm();
        f.setPartNumber(number);
        f.setName(name);
        f.setManufacturer(manufacturer);
        f.setUnitPrice(new BigDecimal(price));
        f.setMinQuantity(min);
        return inventory.createPart(f);
    }

    private void deliver(Supplier supplier, Part part, int qty, String cost) {
        DeliveryForm f = new DeliveryForm();
        f.setSupplierId(supplier.getId());
        f.setPartId(part.getId());
        f.setQuantity(qty);
        f.setUnitCost(new BigDecimal(cost));
        inventory.receiveDelivery(f);
    }

    private Customer customer(String first, String last, String phone) {
        CustomerForm f = new CustomerForm();
        f.setFirstName(first);
        f.setLastName(last);
        f.setPhone(phone);
        return customerService.create(f);
    }

    private Car car(Customer owner, String plate, String make, String model, int year, String engine, int km) {
        CarForm f = new CarForm();
        f.setLicensePlate(plate);
        f.setMake(make);
        f.setModel(model);
        f.setProductionYear(year);
        f.setEngineType(engine);
        f.setCurrentMileage(km);
        return carService.create(owner.getId(), f);
    }

    private RepairOrder order(Car car, int km, String problem, Priority priority, Specialization spec) {
        OrderForm f = new OrderForm();
        f.setCarId(car.getId());
        f.setMileage(km);
        f.setProblemDescription(problem);
        f.setPriority(priority);
        f.setRequiredSpecialization(spec);
        f.setAutoAssign(true);
        return orderService.create(f);
    }

    private void work(RepairOrder order, String mechanic, String diagnosis, String labor, String hours, Part part, int qty) {
        loginAs(mechanic, Role.MECHANIC);
        workService.saveDiagnosis(order.getId(), diagnosis);
        workService.addLabor(order.getId(), labor, new BigDecimal(hours));
        workService.issuePart(order.getId(), part.getId(), qty);
    }

    /** Приключва поръчката и я „премества“ назад във времето, за да има данни в справките. */
    private void finish(RepairOrder order, boolean delivered, int daysAgo) {
        orderService.changeStatus(order.getId(), OrderStatus.COMPLETED);
        loginAs("reception", Role.RECEPTIONIST);
        if (delivered) {
            orderService.changeStatus(order.getId(), OrderStatus.DELIVERED);
        }
        em.flush(); // първо записваме промените от JPA, после местим датите със SQL
        String shift = "interval '" + daysAgo + " days'";
        jdbc.update("update repair_order set created_at = created_at - " + shift + " - interval '1 day', "
                + "started_at = started_at - " + shift + ", completed_at = completed_at - " + shift + ", "
                + "delivered_at = delivered_at - " + shift + ", due_date = due_date - " + shift + " where id = ?", order.getId());
        jdbc.update("update labor_entry set created_at = created_at - " + shift + " where order_id = ?", order.getId());
        jdbc.update("update order_part set issued_at = issued_at - " + shift + " where order_id = ?", order.getId());
    }
}
