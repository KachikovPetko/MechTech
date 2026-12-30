package bg.tuvarna.mechtech;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.TimeZone;

/**
 * База за интеграционните тестове - вдига цялото приложение срещу истинска
 * PostgreSQL в Docker (Testcontainers). AI моделът и периодичните задачи са изключени,
 * за да са тестовете бързи и повторяеми. Контекстът се преизползва между тестовете.
 */
@SpringBootTest(properties = {
        "app.scheduling.enabled=false",
        "app.demo-data-append=true",
        "app.ai.enabled=false",
        "app.ai.classifier.enabled=false",
        "app.admin.password=admin123"
})
@Import(TestcontainersConfiguration.class)
public abstract class AbstractIntegrationTest {

    static {
        // като в MechTechApplication.main - всичко по софийско време
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Sofia"));
    }

    @Autowired
    protected JdbcTemplate jdbc;

    /** Всеки тест започва с празни таблици (без администратора). */
    @BeforeEach
    void cleanDatabase() {
        jdbc.execute("""
                TRUNCATE notification, order_part, labor_entry, repair_order, part_delivery, part, supplier,
                         car, customer, mechanic_profile RESTART IDENTITY CASCADE
                """);
        jdbc.update("DELETE FROM app_user WHERE role <> 'ADMIN'");
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }
}
