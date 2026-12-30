package bg.tuvarna.mechtech.integration;

import bg.tuvarna.mechtech.AbstractIntegrationTest;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import javax.sql.DataSource;
import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/** V4 върху база с данни в лева - в отделна схема, за да не пречи на останалите тестове. */
class EuroMigrationIntegrationTest extends AbstractIntegrationTest {

    private static final String SCHEMA = "euro_test";

    @Autowired DataSource dataSource;

    @AfterEach
    void dropSchema() {
        jdbc.execute("DROP SCHEMA IF EXISTS " + SCHEMA + " CASCADE");
    }

    @Test
    void convertsOldPricesAndKeepsTotalsEqualToTheirRows() {
        migrateTo("3");
        jdbc.execute("""
                INSERT INTO euro_test.app_user (id, username, password_hash, full_name, role) VALUES (1, 'ivan', 'x', 'Иван', 'MECHANIC');
                INSERT INTO euro_test.mechanic_profile (id, user_id, specialization, hourly_rate) VALUES (1, 1, 'BRAKES', 40);
                INSERT INTO euro_test.customer (id, first_name, last_name, phone) VALUES (1, 'Петър', 'Петров', '0888123456');
                INSERT INTO euro_test.car (id, owner_id, license_plate, make, model) VALUES (1, 1, 'B1234AB', 'VW', 'Golf');
                INSERT INTO euro_test.part (id, part_number, name, unit_price) VALUES (1, 'BP-001', 'Накладки', 85.50);
                INSERT INTO euro_test.supplier (id, name) VALUES (1, 'Интер Карс');
                INSERT INTO euro_test.part_delivery (supplier_id, part_id, quantity, unit_cost) VALUES (1, 1, 3, 50);
                INSERT INTO euro_test.repair_order (id, car_id, mileage, problem_description, priority, status, required_specialization,
                        due_date, labor_total, parts_total, total_amount)
                    VALUES (1, 1, 1000, 'Скърцат спирачки', 'NORMAL', 'COMPLETED', 'BRAKES', now(), 60, 171, 231),
                           (2, 1, 1000, 'Без труд и части', 'NORMAL', 'NEW', 'BRAKES', now(), 0, 0, 0);
                INSERT INTO euro_test.labor_entry (order_id, description, hours, hourly_rate) VALUES (1, 'Смяна', 1.5, 40);
                INSERT INTO euro_test.order_part (order_id, part_id, quantity, unit_price) VALUES (1, 1, 2, 85.50);
                INSERT INTO euro_test.notification (type, message, order_id) VALUES
                    ('ORDER_COMPLETED', 'Готов за получаване. Сума: 231,00 лв.', 1);
                """);

        migrateTo("4");

        assertThat(amount("SELECT hourly_rate FROM euro_test.mechanic_profile")).isEqualByComparingTo("20.45");
        assertThat(amount("SELECT unit_price FROM euro_test.part")).isEqualByComparingTo("43.72");
        assertThat(amount("SELECT unit_cost FROM euro_test.part_delivery")).isEqualByComparingTo("25.56");
        assertThat(amount("SELECT labor_total FROM euro_test.repair_order WHERE id = 1")).isEqualByComparingTo("30.68");
        assertThat(amount("SELECT parts_total FROM euro_test.repair_order WHERE id = 1")).isEqualByComparingTo("87.44");
        assertThat(amount("SELECT total_amount FROM euro_test.repair_order WHERE id = 1")).isEqualByComparingTo("118.12");
        assertThat(amount("SELECT total_amount FROM euro_test.repair_order WHERE id = 2")).isZero();
        assertThat(jdbc.queryForObject("SELECT message FROM euro_test.notification", String.class))
                .isEqualTo("Готов за получаване. Сума: 118.12 €.");
    }

    private void migrateTo(String version) {
        Flyway.configure().dataSource(dataSource).schemas(SCHEMA).target(version).load().migrate();
    }

    private BigDecimal amount(String sql) {
        return jdbc.queryForObject(sql, BigDecimal.class);
    }
}
