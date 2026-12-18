package academy.dealradar.mandatory.mr2;

import static org.assertj.core.api.Assertions.assertThat;

import academy.dealradar.config.AppConfig;
import academy.dealradar.config.ProductConfig;
import academy.dealradar.config.ProviderConfig;
import academy.dealradar.model.Offer;
import academy.dealradar.model.ProviderError;
import academy.dealradar.model.ProviderError.ErrorType;
import academy.dealradar.model.SearchResult;
import academy.dealradar.provider.ProviderAAdapter;
import academy.dealradar.provider.ProviderBAdapter;
import academy.dealradar.provider.ProviderCAdapter;
import academy.dealradar.provider.ProviderClient;
import academy.dealradar.service.OfferSearchService;
import academy.dealradar.service.OfferSelector;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Обязательные тесты: устойчивость к отказам партнёров. */
@DisplayName("MR2. Устойчивость")
class ResilienceTest {

    private static final String PRODUCT = "headphones-x";
    private static final String A = """
            {"title":"A","price":749000,"currency":"RUB","inStock":true,"deliveryDays":2,"link":"https://example.com/a"}
            """;
    private static final String B = """
            {"items":[{"name":"B","cost":{"amount":739000,"currencyCode":"RUB"},"shipping":{"days":5},
                       "available":true,"url":"https://example.com/b"}]}
            """;
    private static final String C = """
            {"offers":[{"caption":"C","price_rub_minor":739000,"delivery_days":3,
                        "in_stock":true,"deeplink":"https://example.com/c"}]}
            """;

    private final ExecutorService handlers = Executors.newVirtualThreadPerTaskExecutor();
    private HttpServer server;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.setExecutor(handlers);
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
        handlers.close();
    }

    @Test
    @DisplayName("Долгий ответ обрывается по timeout, остальные провайдеры обработаны")
    void slowProviderIsTimedOut() throws InterruptedException {
        var release = new CountDownLatch(1);
        server.createContext("/a", exchange -> respond(exchange, 200, A));
        server.createContext("/b", exchange -> {
            await(release);
            exchange.close();
        });
        server.createContext("/c", exchange -> respond(exchange, 200, C));

        try {
            var result = search(1000, 0);
            assertThat(result.providerErrors()).extracting(ProviderError::type).containsExactly(ErrorType.TIMEOUT);
            assertThat(result.offers()).extracting(Offer::providerId).containsExactly("provider-a", "provider-c");
        } finally {
            release.countDown();
        }
    }

    @Test
    @DisplayName("Retry: первый ответ 500, второй 200 — оффер попадает в результат")
    void retryRecoversFromServerError() throws InterruptedException {
        checkRetryAfter(500);
    }

    @Test
    void retriesAfterServiceUnavailable() throws InterruptedException {
        checkRetryAfter(503);
    }

    private void checkRetryAfter(int status) throws InterruptedException {
        var attempts = new AtomicInteger();
        server.createContext("/a", exchange -> {
            if (attempts.incrementAndGet() == 1) {
                respond(exchange, status, "error");
            } else {
                respond(exchange, 200, A);
            }
        });

        var result = search(3000, 2, List.of(provider("a")));

        assertThat(attempts.get()).isEqualTo(2);
        assertThat(result.bestOffer()).map(Offer::providerId).contains("provider-a");
        assertThat(result.providerErrors()).isEmpty();
    }

    @Test
    @DisplayName("Ошибка 429 не теряется и попадает в отчёт")
    void tooManyRequestsIsReported() throws InterruptedException {
        var attempts = new AtomicInteger();
        server.createContext("/b", exchange -> {
            attempts.incrementAndGet();
            respond(exchange, 429, "busy");
        });

        var result = search(3000, 2, List.of(provider("b")));

        assertThat(attempts.get()).isEqualTo(3);
        assertThat(result.providerErrors())
                .extracting(ProviderError::statusCode)
                .containsExactly(429);
        assertThat(result.isSuccessful()).isFalse();
    }

    @Test
    @DisplayName("Деградация: A и C работают, B отвечает 500 — запуск успешен")
    void partialDegradationStillSucceeds() throws InterruptedException {
        server.createContext("/a", exchange -> respond(exchange, 200, A));
        server.createContext("/b", exchange -> respond(exchange, 500, "error"));
        server.createContext("/c", exchange -> respond(exchange, 200, C));

        var result = search(3000, 1);

        assertThat(result.isSuccessful()).isTrue();
        assertThat(result.offers()).extracting(Offer::providerId).containsExactly("provider-a", "provider-c");
        assertThat(result.providerErrors())
                .extracting(ProviderError::providerId)
                .containsExactly("provider-b");
        assertThat(result.providerErrors().getFirst().statusCode()).isEqualTo(500);
        assertThat(result.bestOffer()).map(Offer::providerId).contains("provider-c");
    }

    @Test
    @DisplayName("Провайдеры опрашиваются параллельно, а не по очереди")
    void providersAreQueriedInParallel() throws InterruptedException {
        var arrived = new CountDownLatch(3);
        var responses = Map.of("/a", A, "/b", B, "/c", C);
        server.createContext("/", exchange -> {
            arrived.countDown();
            if (await(arrived)) {
                respond(exchange, 200, responses.get(exchange.getRequestURI().getPath()));
            } else {
                respond(exchange, 500, "Запросы не пересеклись");
            }
        });

        var result = search(6000, 0);

        assertThat(result.providerErrors()).isEmpty();
        assertThat(result.offers())
                .extracting(Offer::providerId)
                .containsExactly("provider-a", "provider-b", "provider-c");
        assertThat(result.bestOffer()).map(Offer::providerId).contains("provider-c");
    }

    @Test
    void timesOutWhileWaitingForBody() throws InterruptedException {
        var headersSent = new AtomicBoolean();
        var release = new CountDownLatch(1);
        server.createContext("/a", exchange -> {
            exchange.sendResponseHeaders(200, 1);
            exchange.getResponseBody().flush();
            headersSent.set(true);
            await(release);
            exchange.close();
        });

        try {
            var result = search(1000, 0, List.of(provider("a")));
            assertThat(headersSent.get()).isTrue();
            assertThat(result.providerErrors()).extracting(ProviderError::type).containsExactly(ErrorType.TIMEOUT);
        } finally {
            release.countDown();
        }
    }

    @Test
    void reportsNetworkErrorWhenConnectionClosesMidResponse() throws InterruptedException {
        var attempts = new AtomicInteger();
        server.createContext("/a", exchange -> {
            attempts.incrementAndGet();
            try (exchange) {
                exchange.sendResponseHeaders(200, 2);
                exchange.getResponseBody().write('{');
                exchange.getResponseBody().flush();
            }
        });

        var result = search(3000, 2, List.of(provider("a")));

        assertThat(attempts.get()).isEqualTo(1);
        assertThat(result.providerErrors()).extracting(ProviderError::type).containsExactly(ErrorType.NETWORK_ERROR);
    }

    @Test
    void keepsEmptyResultWhenOtherProviderReturnsInvalidJson() throws InterruptedException {
        server.createContext("/a", exchange -> respond(exchange, 200, "{"));
        server.createContext("/b", exchange -> respond(exchange, 200, "{\"items\":[]}"));

        var result = search(3000, 0, List.of(provider("a"), provider("b")));

        assertThat(result.isSuccessful()).isTrue();
        assertThat(result.bestOffer()).isEmpty();
        assertThat(result.providerErrors()).extracting(ProviderError::type).containsExactly(ErrorType.INVALID_RESPONSE);
    }

    @Test
    void doesNotRetryNotFound() throws InterruptedException {
        var attempts = new AtomicInteger();
        server.createContext("/a", exchange -> {
            attempts.incrementAndGet();
            respond(exchange, 404, "missing");
        });

        var result = search(3000, 2, List.of(provider("a")));

        assertThat(attempts.get()).isEqualTo(1);
        assertThat(result.providerErrors())
                .extracting(ProviderError::statusCode)
                .containsExactly(404);
    }

    private SearchResult search(int timeout, int retries) throws InterruptedException {
        return search(timeout, retries, List.of(provider("a"), provider("b"), provider("c")));
    }

    private SearchResult search(int timeout, int retries, List<ProviderConfig> providers) throws InterruptedException {
        var product = new ProductConfig(PRODUCT, 700_000);
        var config = new AppConfig(timeout, retries, "RUB", providers, List.of(product));
        try (var http = HttpClient.newHttpClient();
                var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var service = new OfferSearchService(
                    new ProviderClient(http),
                    Map.of(
                            "provider-a",
                            new ProviderAAdapter(),
                            "provider-b",
                            new ProviderBAdapter(),
                            "provider-c",
                            new ProviderCAdapter()),
                    new OfferSelector(),
                    executor);
            return service.search(config, product);
        }
    }

    private ProviderConfig provider(String id) {
        var url = URI.create("http://localhost:" + server.getAddress().getPort() + "/" + id);
        return new ProviderConfig("provider-" + id, url);
    }

    private static boolean await(CountDownLatch latch) {
        try {
            return latch.await(4, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private static void respond(HttpExchange exchange, int status, String body) throws IOException {
        var bytes = body.getBytes(StandardCharsets.UTF_8);
        try (exchange) {
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
        }
    }
}
