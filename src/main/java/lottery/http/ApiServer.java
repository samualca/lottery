package lottery.http;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import lottery.model.Draw;
import lottery.model.Ticket;
import lottery.service.ApplicationException;
import lottery.service.LotteryService;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Executors;

public final class ApiServer {
    private final int port;
    private final LotteryService lotteryService;
    private final ObjectMapper objectMapper;

    public ApiServer(int port, LotteryService lotteryService) {
        this.port = port;
        this.lotteryService = lotteryService;
        this.objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
    }

    public void start() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", this::handle);
        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();
        System.out.printf("Lottery API started on port %d%n", port);
    }

    private void handle(HttpExchange exchange) throws IOException {
        try {
            dispatch(exchange);
        } catch (ApplicationException error) {
            writeJson(exchange, error.statusCode(), new ErrorResponse(error.getMessage()));
        } catch (Exception error) {
            writeJson(exchange, 500, new ErrorResponse("Internal server error"));
        } finally {
            exchange.close();
        }
    }

    private void dispatch(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        List<String> path = pathSegments(exchange.getRequestURI().getPath());

        if (path.size() == 1 && path.get(0).equals("draws")) {
            if (method.equals("POST")) {
                Draw draw = lotteryService.createDraw();
                writeJson(exchange, 201, DrawResponse.from(draw));
                return;
            }
            if (method.equals("GET")) {
                List<DrawResponse> draws = lotteryService.getActiveDraws().stream()
                        .map(DrawResponse::from)
                        .toList();
                writeJson(exchange, 200, draws);
                return;
            }
            throw new ApplicationException(405, "Method not allowed");
        }

        if (path.size() == 3 && path.get(0).equals("draws") && path.get(2).equals("tickets")) {
            if (!method.equals("POST")) {
                throw new ApplicationException(405, "Method not allowed");
            }

            long drawId = parseId(path.get(1), "draw id");
            CreateTicketRequest request = readJson(exchange, CreateTicketRequest.class);
            Ticket ticket = lotteryService.createTicket(drawId, request.numbers());
            writeJson(exchange, 201, TicketResponse.from(ticket));
            return;
        }

        if (path.size() == 3 && path.get(0).equals("draws") && path.get(2).equals("complete")) {
            if (!method.equals("POST")) {
                throw new ApplicationException(405, "Method not allowed");
            }

            long drawId = parseId(path.get(1), "draw id");
            Draw draw = lotteryService.completeDraw(drawId);
            writeJson(exchange, 200, DrawResponse.from(draw));
            return;
        }

        if (path.size() == 2 && path.get(0).equals("tickets")) {
            if (!method.equals("GET")) {
                throw new ApplicationException(405, "Method not allowed");
            }

            long ticketId = parseId(path.get(1), "ticket id");
            Ticket ticket = lotteryService.getTicket(ticketId);
            writeJson(exchange, 200, TicketResponse.from(ticket));
            return;
        }

        throw new ApplicationException(404, "Endpoint not found");
    }

    private <T> T readJson(HttpExchange exchange, Class<T> type) {
        try {
            return objectMapper.readValue(exchange.getRequestBody(), type);
        } catch (JsonProcessingException error) {
            throw new ApplicationException(400, "Invalid JSON body", error);
        } catch (IOException error) {
            throw new ApplicationException(400, "Cannot read request body", error);
        }
    }

    private long parseId(String rawId, String label) {
        try {
            long id = Long.parseLong(rawId);
            if (id <= 0) {
                throw new NumberFormatException("id must be positive");
            }
            return id;
        } catch (NumberFormatException error) {
            throw new ApplicationException(400, "Invalid " + label, error);
        }
    }

    private List<String> pathSegments(String path) {
        String normalized = path == null ? "" : path.strip();
        if (normalized.isEmpty() || normalized.equals("/")) {
            return List.of();
        }

        return Arrays.stream(normalized.split("/"))
                .filter(segment -> !segment.isBlank())
                .toList();
    }

    private void writeJson(HttpExchange exchange, int statusCode, Object body) throws IOException {
        byte[] response = objectMapper.writeValueAsBytes(body);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(statusCode, response.length);

        try (OutputStream outputStream = exchange.getResponseBody()) {
            outputStream.write(response);
        }
    }

    private record CreateTicketRequest(List<Integer> numbers) {
    }

    private record DrawResponse(
            long id,
            String status,
            List<Integer> winningCombination,
            String createdAt,
            String completedAt
    ) {
        private static DrawResponse from(Draw draw) {
            return new DrawResponse(
                    draw.id(),
                    draw.status().name(),
                    draw.winningCombination(),
                    draw.createdAt().toString(),
                    draw.completedAt() == null ? null : draw.completedAt().toString()
            );
        }
    }

    private record TicketResponse(
            long id,
            long drawId,
            List<Integer> numbers,
            String status,
            String createdAt
    ) {
        private static TicketResponse from(Ticket ticket) {
            return new TicketResponse(
                    ticket.id(),
                    ticket.drawId(),
                    ticket.numbers(),
                    ticket.status().name(),
                    ticket.createdAt().toString()
            );
        }
    }

    private record ErrorResponse(String error) {
    }
}
