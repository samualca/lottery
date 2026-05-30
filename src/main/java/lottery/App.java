package lottery;

import lottery.config.AppConfig;
import lottery.db.Database;
import lottery.http.ApiServer;
import lottery.repository.DrawRepository;
import lottery.repository.TicketRepository;
import lottery.service.LotteryService;

import java.io.IOException;

public final class App {
    private App() {
    }

    public static void main(String[] args) throws IOException {
        AppConfig config = AppConfig.fromEnvironment();
        Database database = new Database(config);
        database.initializeWithRetry();

        LotteryService lotteryService = new LotteryService(
                database,
                new DrawRepository(),
                new TicketRepository()
        );

        ApiServer apiServer = new ApiServer(config.port(), lotteryService);
        apiServer.start();
    }
}
