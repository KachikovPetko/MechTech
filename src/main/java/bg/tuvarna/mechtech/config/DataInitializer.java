package bg.tuvarna.mechtech.config;

import bg.tuvarna.mechtech.service.EventLogService;
import bg.tuvarna.mechtech.service.UserService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * При първо стартиране създава администратор, ако няма такъв.
 * Паролата идва от настройката app.admin.password (променлива ADMIN_PASSWORD).
 */
@Component
@Order(1)
public class DataInitializer implements ApplicationRunner {

    private static final Logger log = LogManager.getLogger(DataInitializer.class);

    private final UserService userService;
    private final EventLogService eventLog;
    private final StartupLock lock;
    private final String adminUsername;
    private final String adminPassword;

    public DataInitializer(UserService userService,
                           EventLogService eventLog,
                           StartupLock lock,
                           @Value("${app.admin.username}") String adminUsername,
                           @Value("${app.admin.password}") String adminPassword) {
        this.userService = userService;
        this.eventLog = eventLog;
        this.lock = lock;
        this.adminUsername = adminUsername;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (userService.adminExists()) {
            return;
        }
        lock.run(this::createAdminIfMissing);
    }

    private void createAdminIfMissing() {
        if (userService.adminExists()) {
            return;
        }
        userService.createAdmin(adminUsername, adminPassword, "Администратор");
        eventLog.log("system", "ADMIN_CREATED", adminUsername);
        log.warn("Създаден е администратор '{}'. Смени паролата през ADMIN_PASSWORD при качване онлайн!", adminUsername);
    }
}
