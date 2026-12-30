package bg.tuvarna.mechtech.config;

import bg.tuvarna.mechtech.model.*;
import bg.tuvarna.mechtech.model.enums.*;
import bg.tuvarna.mechtech.repository.AppUserRepository;
import bg.tuvarna.mechtech.repository.CustomerRepository;
import bg.tuvarna.mechtech.repository.PartRepository;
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

import java.math.BigDecimal;
import java.util.List;

/**
 * Демо данни за онлайн версията и за защитата - служители, клиенти, коли, склад и поръчки
 * в различни статуси, с история за последните два месеца. Пуска се при app.demo-data=true и само ако още
 * няма клиенти. С app.demo-data-append=true се добавят веднъж и към база, в която вече има данни.
 */
@Component
@Order(2)
@ConditionalOnProperty(name = "app.demo-data", havingValue = "true")
public class DemoDataSeeder implements ApplicationRunner {

    private static final Logger log = LogManager.getLogger(DemoDataSeeder.class);

    /** Част, която има само в демо данните - по нея се познава, че вече са заредени. */
    private static final String MARKER_PART = "BP-1001";

    private final CustomerRepository customerRepository;
    private final AppUserRepository userRepository;
    private final PartRepository partRepository;
    private final UserService userService;
    private final CustomerService customerService;
    private final CarService carService;
    private final InventoryService inventory;
    private final OrderService orderService;
    private final OrderWorkService workService;
    private final JdbcTemplate jdbc;
    private final StartupLock lock;
    private final EntityManager em;
    private final String demoPassword;
    private final boolean append;

    public DemoDataSeeder(CustomerRepository customerRepository, AppUserRepository userRepository,
                          PartRepository partRepository, UserService userService,
                          CustomerService customerService, CarService carService, InventoryService inventory,
                          OrderService orderService, OrderWorkService workService, JdbcTemplate jdbc,
                          StartupLock lock, EntityManager em,
                          @Value("${app.demo-password:demo123}") String demoPassword,
                          @Value("${app.demo-data-append:false}") boolean append) {
        this.lock = lock;
        this.em = em;
        this.customerRepository = customerRepository;
        this.userRepository = userRepository;
        this.partRepository = partRepository;
        this.userService = userService;
        this.customerService = customerService;
        this.carService = carService;
        this.inventory = inventory;
        this.orderService = orderService;
        this.workService = workService;
        this.jdbc = jdbc;
        this.demoPassword = demoPassword;
        this.append = append;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!needed()) {
            return;
        }
        try {
            // всичко в една транзакция - ако нещо се счупи, базата остава празна
            lock.run(() -> {
                if (needed()) { // друго копие може да ги е заредило, докато това е чакало
                    log.info("Зареждам демо данни...");
                    seed();
                    log.info("Демо данните са заредени. Вход: reception / ivan / georgi с парола от DEMO_PASSWORD");
                }
            });
        } catch (RuntimeException ex) {
            // демо данните не са задължителни - приложението продължава да работи
            log.error("Демо данните не можаха да се заредят: {}", ex.getMessage(), ex);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private boolean needed() {
        return !partRepository.existsByPartNumberIgnoreCase(MARKER_PART) && (customerRepository.count() == 0 || append);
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
        staff("kalin", "Калин Тодоров", Role.MECHANIC, Specialization.SUSPENSION, "24");
        staff("dimitar", "Димитър Николов", Role.MECHANIC, Specialization.GENERAL, "20");

        loginAs("reception", Role.RECEPTIONIST);
        Supplier inter = supplier("Интер Карс Варна", "052 600 600");
        Supplier auto = supplier("Ауто Партс ООД", "0888 111 222");

        Part pads = part(MARKER_PART, "Спирачни накладки предни", "Bosch", "43.70", 2);
        Part rearPads = part("BP-1002", "Спирачни накладки задни", "Bosch", "38.50", 2);
        Part discs = part("BD-2001", "Спирачни дискове предни (к-т)", "Brembo", "92.00", 1);
        Part oilFilter = part("OF-3001", "Маслен филтър", "Mann", "9.70", 3);
        Part oil = part("EO-3002", "Двигателно масло 5W-30 (5 л)", "Castrol", "45.50", 2);
        Part plugs = part("SP-4001", "Запалителна свещ", "NGK", "7.40", 4);
        Part egr = part("EG-4002", "EGR клапан", "Pierburg", "142.00", 1);
        Part battery = part("BT-5001", "Акумулатор 74Ah", "Varta", "125.00", 1);
        Part bulb = part("LB-5002", "Крушка H7", "Philips", "6.10", 4);
        Part shock = part("SA-6001", "Амортисьор преден", "Sachs", "69.00", 1);
        Part cabin = part("CF-7001", "Филтър купе", "Mann", "12.30", 2);
        Part clutch = part("CL-8001", "Съединител (к-т)", "LuK", "189.00", 1);
        Part coolant = part("AC-9001", "Фреон R134a, зареждане", "Hella", "38.00", 2);

        deliver(inter, pads, 6, "26.60", 62);
        deliver(inter, rearPads, 4, "23.10", 62);
        deliver(inter, discs, 2, "56.20", 62);
        deliver(auto, oilFilter, 10, "4.90", 61);
        deliver(auto, oil, 5, "28.10", 61);
        deliver(inter, plugs, 12, "3.60", 61);
        deliver(inter, clutch, 2, "118.00", 60);
        deliver(inter, egr, 1, "88.00", 45);
        deliver(auto, bulb, 10, "2.60", 45);
        deliver(inter, shock, 4, "40.90", 33);
        deliver(auto, coolant, 5, "19.50", 33);
        deliver(auto, cabin, 3, "6.10", 33);
        deliver(auto, battery, 2, "87.00", 14);
        deliver(auto, oil, 3, "28.40", 6);

        Car golf = car(customer("Петър", "Стоянов", "0888 200 101"), "В 4821 НК", "Volkswagen", "Golf 6", 2010, "1.6 TDI", 198_000);
        Car octavia = car(customer("Елена", "Георгиева", "0899 200 102"), "В 5678 ВН", "Skoda", "Octavia", 2016, "1.4 TSI", 138_000);
        Customer nikolay = customer("Николай", "Тодоров", "0877 200 103");
        Car corolla = car(nikolay, "В 9012 КМ", "Toyota", "Corolla", 2019, "1.8 Hybrid", 84_000);
        Car astra = car(nikolay, "В 3456 ТТ", "Opel", "Astra H", 2008, "1.6 бензин", 258_000);
        Car bmw = car(customer("Десислава", "Маринова", "0886 200 104"), "В 7710 РХ", "BMW", "320d", 2014, "2.0 дизел", 176_000);
        Car clio = car(customer("Стефан", "Илиев", "0878 200 105"), "ТХ 2245 АС", "Renault", "Clio", 2017, "1.5 dCi", 92_000);
        Car transit = car(customer("Красимир", "Ангелов", "0889 200 106"), "В 6093 СА", "Ford", "Transit", 2015, "2.2 TDCi", 241_000);
        Car i30 = car(customer("Габриела", "Петкова", "0895 200 107"), "В 1180 МТ", "Hyundai", "i30", 2020, "1.0 T-GDI", 51_000);
        Car mercedes = car(customer("Тодор", "Василев", "0887 200 108"), "СВ 3907 КР", "Mercedes-Benz", "C 220", 2012, "2.2 CDI", 205_000);

        // история - предадени поръчки за последните два месеца, от най-старата
        history(58, order(golf, 199_000, "Скърцат предните спирачки при спиране", Priority.HIGH, Specialization.BRAKES),
                "Износени предни накладки, дисковете са в норма", "Смяна на предни накладки", "1.5", pads, 1);
        history(52, order(transit, 242_000, "Съединителят приплъзва под товар", Priority.HIGH, Specialization.TRANSMISSION),
                "Износен феродов диск", "Смяна на съединител", "5", clutch, 1);
        history(47, order(octavia, 139_500, "Годишно обслужване", Priority.LOW, Specialization.GENERAL),
                "Планово обслужване", "Смяна на масло и маслен филтър", "1", oil, 1, oilFilter, 1);
        history(41, order(bmw, 177_500, "Пуши и губи мощност при изпреварване", Priority.NORMAL, Specialization.ENGINE),
                "EGR клапанът е блокирал отворен", "Смяна на EGR клапан и изчистване на грешките", "2.5", egr, 1);
        history(36, order(clio, 93_000, "Не светят късите светлини", Priority.NORMAL, Specialization.ELECTRICAL),
                "Изгорели крушки, инсталацията е в норма", "Смяна на крушки и регулиране на фаровете", "0.5", bulb, 2);
        history(31, order(astra, 259_500, "Трака отпред на неравности", Priority.NORMAL, Specialization.SUSPENSION),
                "Течащи предни амортисьори", "Смяна на два предни амортисьора", "3", shock, 2);
        history(26, order(corolla, 86_000, "Климатикът не охлажда", Priority.LOW, Specialization.AIR_CONDITIONING),
                "Ниско налягане на фреона, няма теч", "Зареждане на климатика и смяна на филтър", "1.5", coolant, 1, cabin, 1);
        history(22, order(i30, 52_500, "Смяна на масло", Priority.LOW, Specialization.GENERAL),
                "Планово обслужване", "Смяна на масло и маслен филтър", "1", oil, 1, oilFilter, 1);
        history(17, order(mercedes, 207_000, "Воланът вибрира при спиране от висока скорост", Priority.HIGH, Specialization.BRAKES),
                "Деформирани предни дискове", "Смяна на предни дискове и накладки", "2.5", discs, 1, pads, 1);
        history(12, order(transit, 245_000, "Не пали след престой през нощта", Priority.URGENT, Specialization.ELECTRICAL),
                "Акумулаторът не държи заряд", "Смяна на акумулатор и проверка на алтернатора", "0.75", battery, 1);
        history(8, order(astra, 261_000, "Прескача на студен двигател", Priority.NORMAL, Specialization.ENGINE),
                "Износени запалителни свещи", "Смяна на свещи", "1", plugs, 4);
        history(5, order(octavia, 144_000, "Стърже отзад при спиране", Priority.HIGH, Specialization.BRAKES),
                "Задните накладки са до метал", "Смяна на задни накладки", "1.5", rearPads, 1);

        // приключена преди 2 дни - чака клиента
        RepairOrder ready = order(bmw, 180_500, "Годишно обслужване - масло и филтри", Priority.LOW, Specialization.GENERAL);
        work(ready, "Планово обслужване", "Смяна на масло, маслен филтър и филтър купе", "1.25", oil, 1, oilFilter, 1, cabin, 1);
        finish(ready, false, 2);

        // в ремонт
        RepairOrder inRepair = order(corolla, 88_000, "Колата не пали сутрин, стартерът цъка", Priority.URGENT, Specialization.ELECTRICAL);
        asMechanicOf(inRepair);
        workService.saveDiagnosis(inRepair.getId(), "Окислени клеми, проверява се и акумулаторът");
        loginAs("reception", Role.RECEPTIONIST);

        // чака части
        RepairOrder waiting = order(mercedes, 208_500, "Губи мощност и пуши черно", Priority.HIGH, Specialization.ENGINE);
        asMechanicOf(waiting);
        workService.saveDiagnosis(waiting.getId(), "Повреден EGR клапан, няма наличен в склада");
        orderService.changeStatus(waiting.getId(), OrderStatus.WAITING_PARTS);
        loginAs("reception", Role.RECEPTIONIST);

        // разпределена, още не е започната
        order(clio, 95_500, "При смяна на скоростите се чува стържене", Priority.NORMAL, Specialization.TRANSMISSION);

        // просрочена (за известията)
        RepairOrder late = order(golf, 203_500, "Трака отпред на неравности", Priority.NORMAL, Specialization.SUSPENSION);
        em.flush();
        jdbc.update("update repair_order set due_date = now() - interval '1 day', created_at = now() - interval '6 days' where id = ?",
                late.getId());

        // нова, още не е разпределена
        order(i30, 53_000, "Хлътнала предна дясна врата след паркинг", Priority.LOW, Specialization.BODYWORK, false);
    }

    /** Съществуващ служител със същото потребителско име не се пипа. */
    private void staff(String username, String name, Role role, Specialization spec, String rate) {
        if (userRepository.existsByUsername(username)) {
            return;
        }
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

    private void deliver(Supplier supplier, Part part, int qty, String cost, int daysAgo) {
        DeliveryForm f = new DeliveryForm();
        f.setSupplierId(supplier.getId());
        f.setPartId(part.getId());
        f.setQuantity(qty);
        f.setUnitCost(new BigDecimal(cost));
        PartDelivery delivery = inventory.receiveDelivery(f);
        em.flush();
        jdbc.update("update part_delivery set delivered_at = delivered_at - make_interval(days => ?) where id = ?",
                daysAgo, delivery.getId());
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
        return order(car, km, problem, priority, spec, true);
    }

    private RepairOrder order(Car car, int km, String problem, Priority priority, Specialization spec, boolean autoAssign) {
        OrderForm f = new OrderForm();
        f.setCarId(car.getId());
        f.setMileage(km);
        f.setProblemDescription(problem);
        f.setPriority(priority);
        f.setRequiredSpecialization(spec);
        f.setAutoAssign(autoAssign);
        return orderService.create(f);
    }

    private void asMechanicOf(RepairOrder order) {
        if (order.getMechanic() == null) {
            throw new IllegalStateException("Няма свободен механик за демо поръчка #" + order.getId());
        }
        loginAs(order.getMechanic().getUser().getUsername(), Role.MECHANIC);
    }

    private void history(int daysAgo, RepairOrder order, String diagnosis, String labor, String hours, Object... partsAndQuantities) {
        work(order, diagnosis, labor, hours, partsAndQuantities);
        finish(order, true, daysAgo);
    }

    /** Работата я въвежда механикът, на когото поръчката е разпределена. Частите са двойки: част, брой. */
    private void work(RepairOrder order, String diagnosis, String labor, String hours, Object... partsAndQuantities) {
        asMechanicOf(order);
        workService.saveDiagnosis(order.getId(), diagnosis);
        workService.addLabor(order.getId(), labor, new BigDecimal(hours));
        for (int i = 0; i < partsAndQuantities.length; i += 2) {
            workService.issuePart(order.getId(), ((Part) partsAndQuantities[i]).getId(), (int) partsAndQuantities[i + 1]);
        }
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
        jdbc.update("update notification set created_at = created_at - " + shift + ", is_read = ? where order_id = ?",
                delivered, order.getId());
    }
}
