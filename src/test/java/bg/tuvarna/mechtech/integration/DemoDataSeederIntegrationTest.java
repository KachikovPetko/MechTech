package bg.tuvarna.mechtech.integration;

import bg.tuvarna.mechtech.AbstractIntegrationTest;
import bg.tuvarna.mechtech.config.DemoDataSeeder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.AutowireCapableBeanFactory;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/** Демо данните минават през истинските услуги, така че трябва да спазват правилата на системата. */
@ExtendWith(OutputCaptureExtension.class)
class DemoDataSeederIntegrationTest extends AbstractIntegrationTest {

    @Autowired AutowireCapableBeanFactory beans;

    @BeforeEach
    void existingData() {
        jdbc.update("INSERT INTO app_user (id, username, password_hash, full_name, role) VALUES (1000, 'ivan', 'x', 'Моят Иван', 'MECHANIC')");
        jdbc.update("INSERT INTO mechanic_profile (user_id, specialization, hourly_rate) VALUES (1000, 'BRAKES', 20)");
        jdbc.update("INSERT INTO customer (first_name, last_name, phone) VALUES ('Мой', 'Клиент', '0888000000')");
    }

    @Test
    void addsHistoryOnceNextToExistingRecords() {
        seed();

        assertThat(count("customer")).isEqualTo(9);
        assertThat(jdbc.queryForObject("SELECT full_name FROM app_user WHERE username = 'ivan'", String.class)).isEqualTo("Моят Иван");
        assertThat(count("repair_order WHERE status = 'DELIVERED'")).isEqualTo(12);
        assertThat(jdbc.queryForObject("SELECT count(DISTINCT status) FROM repair_order", Long.class)).isEqualTo(6);
        assertThat(count("repair_order WHERE completed_at < created_at OR due_date < created_at AND status = 'DELIVERED'")).isZero();
        assertThat(count("repair_order o WHERE total_amount <> labor_total + parts_total")).isZero();
        // наличността е равна на доставеното минус изписаното
        assertThat(count("""
                part p WHERE quantity_in_stock <> (SELECT COALESCE(SUM(quantity), 0) FROM part_delivery d WHERE d.part_id = p.id)
                                                - (SELECT COALESCE(SUM(quantity), 0) FROM order_part o WHERE o.part_id = p.id)
                """)).isZero();

        long orders = count("repair_order");
        seed();
        assertThat(count("repair_order")).isEqualTo(orders);
    }

    /** Открито при качването във Vercel: няколко копия тръгват едновременно върху празна база. */
    @Test
    void copiesStartedTogetherLoadTheDataOnce(CapturedOutput output) {
        CompletableFuture.allOf(Stream.generate(() -> CompletableFuture.runAsync(this::seed)).limit(4)
                .toArray(CompletableFuture[]::new)).join();

        assertThat(count("customer")).isEqualTo(9);
        assertThat(count("repair_order")).isEqualTo(18);
        assertThat(output).doesNotContain("не можаха да се заредят");
    }

    private void seed() {
        beans.createBean(DemoDataSeeder.class).run(new DefaultApplicationArguments());
    }

    private long count(String from) {
        return jdbc.queryForObject("SELECT count(*) FROM " + from, Long.class);
    }
}
