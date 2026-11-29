package bg.tuvarna.mechtech;

import bg.tuvarna.mechtech.repository.AppUserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

/** Приложението стартира, миграциите минават и схемата съвпада с JPA модела (ddl-auto=validate). */
class MechTechApplicationTests extends AbstractIntegrationTest {

    @Autowired
    AppUserRepository users;

    @Test
    void contextLoadsAndAdminIsCreated() {
        assertThat(users.findByUsername("admin")).isPresent();
    }

    @Test
    void allMigrationsAreApplied() {
        Integer count = jdbc.queryForObject("select count(*) from flyway_schema_history where success", Integer.class);
        assertThat(count).isGreaterThanOrEqualTo(2);
    }
}
