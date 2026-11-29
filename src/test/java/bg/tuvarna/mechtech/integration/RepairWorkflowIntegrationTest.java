package bg.tuvarna.mechtech.integration;

import bg.tuvarna.mechtech.AbstractIntegrationTest;
import bg.tuvarna.mechtech.model.*;
import bg.tuvarna.mechtech.model.enums.*;
import bg.tuvarna.mechtech.repository.NotificationRepository;
import bg.tuvarna.mechtech.repository.PartRepository;
import bg.tuvarna.mechtech.repository.RepairOrderRepository;
import bg.tuvarna.mechtech.service.*;
import bg.tuvarna.mechtech.service.OrderWorkService.IssueResult;
import bg.tuvarna.mechtech.service.report.ReportDtos.Period;
import bg.tuvarna.mechtech.service.report.ReportService;
import bg.tuvarna.mechtech.web.form.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Интеграционен тест на целия процес през истинските услуги и база:
 * служители -> клиент и кола -> склад -> поръчка с автоматично разпределяне ->
 * работа на механика -> приключване -> известия -> справки.
 */
class RepairWorkflowIntegrationTest extends AbstractIntegrationTest {

    @Autowired UserService userService;
    @Autowired CustomerService customerService;
    @Autowired CarService carService;
    @Autowired InventoryService inventory;
    @Autowired OrderService orderService;
    @Autowired OrderWorkService workService;
    @Autowired ReportService reports;
    @Autowired RepairOrderRepository orderRepository;
    @Autowired PartRepository partRepository;
    @Autowired NotificationRepository notificationRepository;

    private Car car;
    private Part pads;

    private void loginAs(String username, Role role) {
        SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                username, "n/a", List.of(new SimpleGrantedAuthority("ROLE_" + role.name()))));
    }

    @BeforeEach
    void setUpData() {
        loginAs("admin", Role.ADMIN);
        userService.createStaff(staff("maria", Role.RECEPTIONIST, null));
        userService.createStaff(staff("ivan", Role.MECHANIC, Specialization.BRAKES));
        userService.createStaff(staff("georgi", Role.MECHANIC, Specialization.ENGINE));

        loginAs("maria", Role.RECEPTIONIST);
        CustomerForm c = new CustomerForm();
        c.setFirstName("Петър");
        c.setLastName("Димитров");
        c.setPhone("0888123456");
        Customer customer = customerService.create(c);

        CarForm cf = new CarForm();
        cf.setLicensePlate("в 1234 ав");
        cf.setMake("Volkswagen");
        cf.setModel("Golf");
        cf.setCurrentMileage(200_000);
        car = carService.create(customer.getId(), cf);

        PartForm pf = new PartForm();
        pf.setPartNumber("bp-001");
        pf.setName("Спирачни накладки предни");
        pf.setUnitPrice(new BigDecimal("85.50"));
        pf.setMinQuantity(1);
        pads = inventory.createPart(pf);

        SupplierForm sf = new SupplierForm();
        sf.setName("AutoParts");
        Supplier supplier = inventory.createSupplier(sf);

        DeliveryForm df = new DeliveryForm();
        df.setSupplierId(supplier.getId());
        df.setPartId(pads.getId());
        df.setQuantity(3);
        df.setUnitCost(new BigDecimal("50"));
        inventory.receiveDelivery(df);
    }

    private static UserForm staff(String username, Role role, Specialization spec) {
        UserForm f = new UserForm();
        f.setUsername(username);
        f.setPassword("secret1");
        f.setFullName(username.toUpperCase());
        f.setRole(role);
        f.setSpecialization(spec);
        f.setHourlyRate(new BigDecimal("40.00"));
        f.setMaxActiveOrders(2);
        return f;
    }

    private RepairOrder newOrder(Specialization spec, int mileage) {
        OrderForm f = new OrderForm();
        f.setCarId(car.getId());
        f.setMileage(mileage);
        f.setProblemDescription("Скърцат спирачките");
        f.setPriority(Priority.HIGH);
        f.setRequiredSpecialization(spec);
        f.setAutoAssign(true);
        return orderService.create(f);
    }

    @Test
    void plateIsNormalizedAndStockIsReceived() {
        assertThat(car.getLicensePlate()).isEqualTo("В1234АВ");
        assertThat(partRepository.findById(pads.getId()).orElseThrow().getQuantityInStock()).isEqualTo(3);
    }

    @Test
    void fullRepairWorkflow() {
        // 1. рецепционистът създава поръчка - отива автоматично при механика по спирачки
        RepairOrder order = newOrder(Specialization.BRAKES, 201_000);
        RepairOrder saved = orderService.findDetails(order.getId());
        assertThat(saved.getStatus()).isEqualTo(OrderStatus.ASSIGNED);
        assertThat(saved.getMechanic().getUser().getUsername()).isEqualTo("ivan");
        assertThat(notificationRepository.findAll())
                .anyMatch(n -> n.getType() == NotificationType.ORDER_ASSIGNED);

        // 2. механикът работи по нея
        loginAs("ivan", Role.MECHANIC);
        workService.saveDiagnosis(order.getId(), "Износени предни накладки");
        workService.addLabor(order.getId(), "Смяна на накладки", new BigDecimal("1.5"));
        assertThat(workService.issuePart(order.getId(), pads.getId(), 2)).isEqualTo(IssueResult.ISSUED);

        // остава 1 бр. = минимума -> известие за ниска наличност
        assertThat(partRepository.findById(pads.getId()).orElseThrow().getQuantityInStock()).isEqualTo(1);
        assertThat(notificationRepository.findAll()).anyMatch(n -> n.getType() == NotificationType.LOW_STOCK);

        // 3. приключва -> известие "готов автомобил" към рецепцията
        orderService.changeStatus(order.getId(), OrderStatus.COMPLETED);
        RepairOrder completed = orderService.findDetails(order.getId());
        assertThat(completed.getLaborTotal()).isEqualByComparingTo("60.00");
        assertThat(completed.getPartsTotal()).isEqualByComparingTo("171.00");
        assertThat(completed.getTotalAmount()).isEqualByComparingTo("231.00");
        assertThat(notificationRepository.findAll())
                .anyMatch(n -> n.getType() == NotificationType.ORDER_COMPLETED && n.getRecipientRole() == Role.RECEPTIONIST);

        // 4. рецепционистът предава колата
        loginAs("maria", Role.RECEPTIONIST);
        orderService.changeStatus(order.getId(), OrderStatus.DELIVERED);
        assertThat(orderRepository.findById(order.getId()).orElseThrow().getDeliveredAt()).isNotNull();

        // 5. справките отразяват всичко
        Period today = Period.of(LocalDate.now(), LocalDate.now());
        assertThat(reports.revenue(today).total()).isEqualByComparingTo("231.00");
        assertThat(reports.partConsumption(today)).singleElement()
                .satisfies(p -> assertThat(p.quantity()).isEqualTo(2));
        assertThat(reports.mechanicLoad(today))
                .filteredOn(m -> m.name().equals("IVAN"))
                .singleElement()
                .satisfies(m -> {
                    assertThat(m.completedOrders()).isEqualTo(1);
                    assertThat(m.hours()).isEqualByComparingTo("1.5");
                });
        assertThat(orderService.historyForCar(car.getId())).hasSize(1);
    }

    @Test
    void shortageNotifiesReceptionAndWaitsForParts() {
        RepairOrder order = newOrder(Specialization.BRAKES, 201_000);
        loginAs("ivan", Role.MECHANIC);

        IssueResult result = workService.issuePart(order.getId(), pads.getId(), 10);

        assertThat(result).isEqualTo(IssueResult.SHORTAGE);
        assertThat(orderRepository.findById(order.getId()).orElseThrow().getStatus()).isEqualTo(OrderStatus.WAITING_PARTS);
        assertThat(notificationRepository.findAll())
                .anyMatch(n -> n.getType() == NotificationType.LOW_STOCK && n.getMessage().contains("Недостатъчна"));
    }

    @Test
    void capacityIsRespectedWhenAssigning() {
        // ivan има капацитет 2 -> третата поръчка по спирачки остава неразпределена
        newOrder(Specialization.BRAKES, 201_000);
        newOrder(Specialization.BRAKES, 201_100);
        RepairOrder third = newOrder(Specialization.BRAKES, 201_200);

        assertThat(orderRepository.findById(third.getId()).orElseThrow().getStatus()).isEqualTo(OrderStatus.NEW);
        assertThat(reports.countByStatus(OrderStatus.ASSIGNED)).isEqualTo(2);
    }
}
