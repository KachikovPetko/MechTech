package bg.tuvarna.mechtech;

import bg.tuvarna.mechtech.model.*;
import bg.tuvarna.mechtech.model.enums.Role;
import bg.tuvarna.mechtech.model.enums.Specialization;

import java.math.BigDecimal;

/** Помощни методи за създаване на обекти в unit тестовете (без база). */
public final class TestData {

    private TestData() {
    }

    public static AppUser user(long id, String username, Role role) {
        AppUser u = new AppUser();
        u.setId(id);
        u.setUsername(username);
        u.setFullName(username + " Test");
        u.setPasswordHash("x");
        u.setRole(role);
        return u;
    }

    public static MechanicProfile mechanic(long id, Specialization spec, int capacity, boolean available) {
        MechanicProfile m = new MechanicProfile();
        m.setId(id);
        m.setUser(user(100 + id, "mech" + id, Role.MECHANIC));
        m.setSpecialization(spec);
        m.setHourlyRate(new BigDecimal("40.00"));
        m.setMaxActiveOrders(capacity);
        m.setAvailable(available);
        return m;
    }

    public static Car car(long id, int mileage) {
        Customer owner = new Customer();
        owner.setId(id);
        owner.setFirstName("Петър");
        owner.setLastName("Петров");
        owner.setPhone("0888000000");
        Car car = new Car();
        car.setId(id);
        car.setOwner(owner);
        car.setLicensePlate("B" + (1000 + id) + "AB");
        car.setMake("Volkswagen");
        car.setModel("Golf");
        car.setCurrentMileage(mileage);
        return car;
    }

    public static Part part(long id, String number, int stock, int min, String price) {
        Part p = new Part();
        p.setId(id);
        p.setPartNumber(number);
        p.setName("Част " + number);
        p.setQuantityInStock(stock);
        p.setMinQuantity(min);
        p.setUnitPrice(new BigDecimal(price));
        return p;
    }
}
