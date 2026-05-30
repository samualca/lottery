package lottery.repository;

import lottery.model.Ticket;
import lottery.model.TicketStatus;

import java.sql.Array;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public final class TicketRepository {
    public Ticket create(Connection connection, long drawId, List<Integer> numbers) throws SQLException {
        String sql = """
                INSERT INTO tickets (draw_id, numbers, status)
                VALUES (?, ?, 'PENDING')
                RETURNING id, draw_id, numbers, status, created_at
                """;

        Array sqlArray = connection.createArrayOf("INTEGER", numbers.toArray(new Integer[0]));
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, drawId);
            statement.setArray(2, sqlArray);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return mapTicket(resultSet);
            }
        } finally {
            sqlArray.free();
        }
    }

    public Optional<Ticket> findById(Connection connection, long id) throws SQLException {
        String sql = """
                SELECT id, draw_id, numbers, status, created_at
                FROM tickets
                WHERE id = ?
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }
                return Optional.of(mapTicket(resultSet));
            }
        }
    }

    public void markResults(Connection connection, long drawId, List<Integer> winningCombination) throws SQLException {
        String sql = """
                UPDATE tickets
                SET status = CASE WHEN numbers = ? THEN 'WIN' ELSE 'LOSE' END
                WHERE draw_id = ? AND status = 'PENDING'
                """;

        Array sqlArray = connection.createArrayOf("INTEGER", winningCombination.toArray(new Integer[0]));
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setArray(1, sqlArray);
            statement.setLong(2, drawId);
            statement.executeUpdate();
        } finally {
            sqlArray.free();
        }
    }

    private Ticket mapTicket(ResultSet resultSet) throws SQLException {
        return new Ticket(
                resultSet.getLong("id"),
                resultSet.getLong("draw_id"),
                readIntegerArray(resultSet, "numbers"),
                TicketStatus.valueOf(resultSet.getString("status")),
                resultSet.getObject("created_at", OffsetDateTime.class)
        );
    }

    private List<Integer> readIntegerArray(ResultSet resultSet, String column) throws SQLException {
        Array sqlArray = resultSet.getArray(column);
        try {
            Integer[] values = (Integer[]) sqlArray.getArray();
            return List.of(values);
        } finally {
            sqlArray.free();
        }
    }
}
