package lottery.service;

import lottery.db.Database;
import lottery.model.Draw;
import lottery.model.DrawStatus;
import lottery.model.Ticket;
import lottery.repository.DrawRepository;
import lottery.repository.TicketRepository;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public final class LotteryService {
    private final Database database;
    private final DrawRepository drawRepository;
    private final TicketRepository ticketRepository;

    public LotteryService(Database database, DrawRepository drawRepository, TicketRepository ticketRepository) {
        this.database = database;
        this.drawRepository = drawRepository;
        this.ticketRepository = ticketRepository;
    }

    public Draw createDraw() {
        return inTransaction(drawRepository::create);
    }

    public List<Draw> getActiveDraws() {
        try (Connection connection = database.getConnection()) {
            return drawRepository.findActive(connection);
        } catch (SQLException error) {
            throw databaseError(error);
        }
    }

    public Ticket createTicket(long drawId, List<Integer> numbers) {
        List<Integer> normalizedNumbers = normalize(numbers);
        return inTransaction(connection -> {
            Draw draw = drawRepository.findByIdForUpdate(connection, drawId)
                    .orElseThrow(() -> new ApplicationException(404, "Draw not found"));

            if (draw.status() != DrawStatus.ACTIVE) {
                throw new ApplicationException(409, "Cannot create ticket for completed draw");
            }

            return ticketRepository.create(connection, drawId, normalizedNumbers);
        });
    }

    public Draw completeDraw(long drawId) {
        return inTransaction(connection -> {
            Draw draw = drawRepository.findByIdForUpdate(connection, drawId)
                    .orElseThrow(() -> new ApplicationException(404, "Draw not found"));

            if (draw.status() != DrawStatus.ACTIVE) {
                throw new ApplicationException(409, "Draw is already completed");
            }

            List<Integer> winningCombination = LotteryRules.generateWinningCombination();
            drawRepository.complete(connection, drawId, winningCombination);
            ticketRepository.markResults(connection, drawId, winningCombination);

            return drawRepository.findById(connection, drawId)
                    .orElseThrow(() -> new ApplicationException(404, "Draw not found"));
        });
    }

    public Ticket getTicket(long ticketId) {
        try (Connection connection = database.getConnection()) {
            return ticketRepository.findById(connection, ticketId)
                    .orElseThrow(() -> new ApplicationException(404, "Ticket not found"));
        } catch (SQLException error) {
            throw databaseError(error);
        }
    }

    private List<Integer> normalize(List<Integer> numbers) {
        try {
            return LotteryRules.normalizeCombination(numbers);
        } catch (IllegalArgumentException error) {
            throw new ApplicationException(400, error.getMessage(), error);
        }
    }

    private <T> T inTransaction(TransactionCallback<T> callback) {
        try (Connection connection = database.getConnection()) {
            connection.setAutoCommit(false);

            try {
                T result = callback.execute(connection);
                connection.commit();
                return result;
            } catch (ApplicationException error) {
                rollback(connection);
                throw error;
            } catch (SQLException error) {
                rollback(connection);
                throw databaseError(error);
            } catch (RuntimeException error) {
                rollback(connection);
                throw error;
            }
        } catch (SQLException error) {
            throw databaseError(error);
        }
    }

    private void rollback(Connection connection) {
        try {
            connection.rollback();
        } catch (SQLException ignored) {
        }
    }

    private ApplicationException databaseError(SQLException error) {
        return new ApplicationException(500, "Database error", error);
    }

    @FunctionalInterface
    private interface TransactionCallback<T> {
        T execute(Connection connection) throws SQLException;
    }
}
