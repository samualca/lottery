package lottery.db;

import lottery.config.AppConfig;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public final class Database {
    private static final int MAX_CONNECT_ATTEMPTS = 30;
    private static final long RETRY_DELAY_MILLIS = 1_000L;

    private final AppConfig config;

    public Database(AppConfig config) {
        this.config = config;
    }

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(config.dbUrl(), config.dbUser(), config.dbPassword());
    }

    public void initializeWithRetry() {
        SQLException lastError = null;

        for (int attempt = 1; attempt <= MAX_CONNECT_ATTEMPTS; attempt++) {
            try (Connection connection = getConnection()) {
                initializeSchema(connection);
                return;
            } catch (SQLException error) {
                lastError = error;
                sleepBeforeRetry();
            }
        }

        throw new IllegalStateException("Database is unavailable after retries", lastError);
    }

    private void initializeSchema(Connection connection) throws SQLException {
        String[] statements = {
                """
                CREATE TABLE IF NOT EXISTS draws (
                    id BIGSERIAL PRIMARY KEY,
                    status VARCHAR(20) NOT NULL,
                    winning_combination INTEGER[],
                    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
                    completed_at TIMESTAMPTZ,
                    CONSTRAINT draws_status_check CHECK (status IN ('ACTIVE', 'COMPLETED')),
                    CONSTRAINT draws_winning_length_check CHECK (
                        winning_combination IS NULL OR array_length(winning_combination, 1) = 6
                    ),
                    CONSTRAINT draws_completion_check CHECK (
                        (status = 'ACTIVE' AND winning_combination IS NULL AND completed_at IS NULL)
                        OR
                        (status = 'COMPLETED' AND winning_combination IS NOT NULL AND completed_at IS NOT NULL)
                    )
                )
                """,
                """
                CREATE TABLE IF NOT EXISTS tickets (
                    id BIGSERIAL PRIMARY KEY,
                    draw_id BIGINT NOT NULL REFERENCES draws(id) ON DELETE CASCADE,
                    numbers INTEGER[] NOT NULL,
                    status VARCHAR(20) NOT NULL,
                    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
                    CONSTRAINT tickets_status_check CHECK (status IN ('PENDING', 'WIN', 'LOSE')),
                    CONSTRAINT tickets_numbers_length_check CHECK (array_length(numbers, 1) = 6)
                )
                """,
                "CREATE INDEX IF NOT EXISTS idx_draws_status ON draws(status)",
                "CREATE INDEX IF NOT EXISTS idx_tickets_draw_id ON tickets(draw_id)",
                "CREATE INDEX IF NOT EXISTS idx_tickets_status ON tickets(status)"
        };

        try (Statement statement = connection.createStatement()) {
            for (String sql : statements) {
                statement.execute(sql);
            }
        }
    }

    private void sleepBeforeRetry() {
        try {
            Thread.sleep(RETRY_DELAY_MILLIS);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for database", interrupted);
        }
    }
}
