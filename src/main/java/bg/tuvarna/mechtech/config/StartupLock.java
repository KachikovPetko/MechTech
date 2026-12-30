package bg.tuvarna.mechtech.config;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Онлайн може да тръгнат няколко копия на приложението едновременно. Началните данни се вкарват едно по едно:
 * копието, което чака, после вижда, че данните вече ги има. PostgreSQL пуска ключалката в края на транзакцията.
 */
@Component
public class StartupLock {

    private static final long KEY = 5544_2026L;

    private final JdbcTemplate jdbc;
    private final TransactionTemplate tx;

    public StartupLock(JdbcTemplate jdbc, TransactionTemplate tx) {
        this.jdbc = jdbc;
        this.tx = tx;
    }

    public void run(Runnable action) {
        tx.executeWithoutResult(status -> {
            jdbc.query("select pg_advisory_xact_lock(?)", rs -> { }, KEY);
            action.run();
        });
    }
}
