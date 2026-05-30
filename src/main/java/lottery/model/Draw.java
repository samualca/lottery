package lottery.model;

import java.time.OffsetDateTime;
import java.util.List;

public record Draw(
        long id,
        DrawStatus status,
        List<Integer> winningCombination,
        OffsetDateTime createdAt,
        OffsetDateTime completedAt
) {
}
