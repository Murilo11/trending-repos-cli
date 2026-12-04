package dev.murilo.trending;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GithubClientTest {

    private static final LocalDate CUTOFF = LocalDate.of(2026, 1, 1);

    private HttpServer server;

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void validResponseReturnsRepositories() throws IOException {
        String body = """
                {
                  "items": [
                    {
                      "full_name": "owner/repo",
                      "description": "descrição",
                      "stargazers_count": 123,
                      "language": "Java",
                      "html_url": "https://github.com/owner/repo"
                    },
                    {
                      "full_name": "owner/other",
                      "description": null,
                      "stargazers_count": 1,
                      "language": null,
                      "html_url": "https://github.com/owner/other"
                    }
                  ]
                }
                """;
        GithubClient client = clientRespondingWith(200, Map.of(), body);

        List<Repository> repositories = client.searchTrending(CUTOFF, 2);

        assertEquals(2, repositories.size());
        assertEquals("owner/repo", repositories.get(0).fullName());
        assertEquals(123, repositories.get(0).stars());
    }

    @Test
    void emptyItemsReturnsExitCode5() throws IOException {
        GithubClient client = clientRespondingWith(200, Map.of(), "{\"items\":[]}");

        TrendingException exception = assertThrows(TrendingException.class,
                () -> client.searchTrending(CUTOFF, 1));

        assertEquals(5, exception.getExitCode());
    }

    @Test
    void forbiddenWithRateLimitHeadersReturnsExitCode2() throws IOException {
        String reset = String.valueOf(Instant.now().plusSeconds(3600).getEpochSecond());
        Map<String, String> headers = Map.of(
                "X-RateLimit-Remaining", "0",
                "X-RateLimit-Reset", reset
        );
        GithubClient client = clientRespondingWith(403, headers, "");

        TrendingException exception = assertThrows(TrendingException.class,
                () -> client.searchTrending(CUTOFF, 1));

        assertEquals(2, exception.getExitCode());
        assertTrue(exception.getMessage().contains("Limite de requisições"));
    }

    @Test
    void forbiddenWithoutRateLimitHeadersReturnsExitCode4() throws IOException {
        GithubClient client = clientRespondingWith(403, Map.of(), "");

        TrendingException exception = assertThrows(TrendingException.class,
                () -> client.searchTrending(CUTOFF, 1));

        assertEquals(4, exception.getExitCode());
        assertTrue(exception.getMessage().contains("status HTTP 403"));
    }

    @Test
    void nonNumericRateLimitResetFallsBackToGenericMessage() throws IOException {
        Map<String, String> headers = Map.of(
                "X-RateLimit-Remaining", "0",
                "X-RateLimit-Reset", "not-a-number"
        );
        GithubClient client = clientRespondingWith(403, headers, "");

        TrendingException exception = assertThrows(TrendingException.class,
                () -> client.searchTrending(CUTOFF, 1));

        assertEquals(2, exception.getExitCode());
        assertTrue(exception.getMessage().contains("Aguarde alguns minutos"));
    }

    @Test
    void unprocessableEntityReturnsExitCode4() throws IOException {
        GithubClient client = clientRespondingWith(422, Map.of(), "");

        TrendingException exception = assertThrows(TrendingException.class,
                () -> client.searchTrending(CUTOFF, 1));

        assertEquals(4, exception.getExitCode());
    }

    @Test
    void serverErrorReturnsExitCode4() throws IOException {
        GithubClient client = clientRespondingWith(500, Map.of(), "");

        TrendingException exception = assertThrows(TrendingException.class,
                () -> client.searchTrending(CUTOFF, 1));

        assertEquals(4, exception.getExitCode());
    }

    @Test
    void brokenJsonReturnsExitCode4() throws IOException {
        GithubClient client = clientRespondingWith(200, Map.of(), "{not valid json");

        TrendingException exception = assertThrows(TrendingException.class,
                () -> client.searchTrending(CUTOFF, 1));

        assertEquals(4, exception.getExitCode());
    }

    @Test
    void serverSlowerThanTimeoutReturnsExitCode3() throws IOException {
        GithubClient client = clientRespondingAfterDelay(1_000, Duration.ofMillis(100));

        TrendingException exception = assertThrows(TrendingException.class,
                () -> client.searchTrending(CUTOFF, 1));

        assertEquals(3, exception.getExitCode());
    }

    private GithubClient clientRespondingWith(int status, Map<String, String> headers, String body) throws IOException {
        return startClient(exchange -> respond(exchange, status, headers, body), Duration.ofSeconds(5));
    }

    private GithubClient clientRespondingAfterDelay(long delayMillis, Duration timeout) throws IOException {
        return startClient(exchange -> {
            try {
                Thread.sleep(delayMillis);
                respond(exchange, 200, Map.of(), "{\"items\":[]}");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (IOException ignored) {
                // O cliente já desistiu da requisição por timeout.
            }
        }, timeout);
    }

    private GithubClient startClient(HttpHandler handler, Duration timeout) throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/search/repositories", handler);
        server.setExecutor(Executors.newCachedThreadPool(runnable -> {
            Thread thread = new Thread(runnable);
            thread.setDaemon(true);
            return thread;
        }));
        server.start();

        String baseUrl = "http://localhost:" + server.getAddress().getPort();
        return new GithubClient(HttpClient.newHttpClient(), baseUrl, timeout);
    }

    private static void respond(HttpExchange exchange, int status, Map<String, String> headers, String body)
            throws IOException {
        headers.forEach((name, value) -> exchange.getResponseHeaders().add(name, value));

        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        if (bytes.length == 0) {
            exchange.sendResponseHeaders(status, -1);
        } else {
            exchange.sendResponseHeaders(status, bytes.length);
            try (OutputStream output = exchange.getResponseBody()) {
                output.write(bytes);
            }
        }
        exchange.close();
    }
}
