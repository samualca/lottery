package lottery.model;

import java.time.OffsetDateTime;
import java.util.List;

public record Ticket(
        long id,
        long drawId,
        List<Integer> numbers,
        TicketStatus status,
        OffsetDateTime createdAt
) {
}
