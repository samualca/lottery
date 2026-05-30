package lottery.repository;

import lottery.model.Draw;
import lottery.model.DrawStatus;

import java.sql.Array;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class DrawRepository {
    public Draw create(Connection connection) throws SQLException {
        String sql = """
                INSERT INTO draws (status)
                VALUES ('ACTIVE')
                RETURNING id, status, winning_combination, created_at, completed_at
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            resultSet.next();
            return mapDraw(resultSet);
        }
    }

    public List<Draw> findActive(Connection connection) throws SQLException {
        String sql = """
                SELECT id, status, winning_combination, created_at, completed_at
                FROM draws
                WHERE status = 'ACTIVE'
                ORDER BY id
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            List<Draw> draws = new ArrayList<>();
            while (resultSet.next()) {
                draws.add(mapDraw(resultSet));
            }
            return draws;
        }
    }

    public Optional<Draw> findById(Connection connection, long id) throws SQLException {
        String sql = """
                SELECT id, status, winning_combination, created_at, completed_at
                FROM draws
                WHERE id = ?
                """;
        return findOne(connection, sql, id);
    }

    public Optional<Draw> findByIdForUpdate(Connection connection, long id) throws SQLException {
        String sql = """
                SELECT id, status, winning_combination, created_at, completed_at
                FROM draws
                WHERE id = ?
                FOR UPDATE
                """;
        return findOne(connection, sql, id);
    }

    public void complete(Connection connection, long id, List<Integer> winningCombination) throws SQLException {
        String sql = """
                UPDATE draws
                SET status = 'COMPLETED',
                    winning_combination = ?,
                    completed_at = now()
                WHERE id = ?
                """;

        Array sqlArray = connection.createArrayOf("INTEGER", winningCombination.toArray(new Integer[0]));
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setArray(1, sqlArray);
            statement.setLong(2, id);
            statement.executeUpdate();
        } finally {
            sqlArray.free();
        }
    }

    private Optional<Draw> findOne(Connection connection, String sql, long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }
                return Optional.of(mapDraw(resultSet));
            }
        }
    }

    private Draw mapDraw(ResultSet resultSet) throws SQLException {
        return new Draw(
                resultSet.getLong("id"),
                DrawStatus.valueOf(resultSet.getString("status")),
                readIntegerArray(resultSet, "winning_combination"),
                resultSet.getObject("created_at", OffsetDateTime.class),
                resultSet.getObject("completed_at", OffsetDateTime.class)
        );
    }

    private List<Integer> readIntegerArray(ResultSet resultSet, String column) throws SQLException {
        Array sqlArray = resultSet.getArray(column);
        if (sqlArray == null) {
            return null;
        }

        try {
            Integer[] values = (Integer[]) sqlArray.getArray();
            return List.of(values);
        } finally {
            sqlArray.free();
        }
    }
}
