package academy.dealradar.cli;

import static org.assertj.core.api.Assertions.assertThat;

import academy.dealradar.mock.MockPartnerServer;
import academy.dealradar.support.CliRunner;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DealRadarCommandTest {
    private static HttpServer server;

    @BeforeAll
    static void startServer() throws IOException {
        server = MockPartnerServer.start(0);
    }

    @AfterAll
    static void stopServer() {
        server.stop(0);
    }

    @Test
    void printsOfferFromProviderAEvenWhenItIsListedLast(@TempDir Path directory) throws IOException {
        var result = run(directory, "", "headphones-x");

        assertThat(result.exitCode()).as(result.toString()).isZero();
        assertThat(result.stdout())
                .contains(
                        "provider-a",
                        "Наушники X (a)",
                        "7 490,00 RUB",
                        "2 дня",
                        "https://partner-a.example/headphones-x");
        assertThat(result.stderr()).isEmpty();
    }

    @Test
    void reportsEmptyResponseAsSuccessfulSearch(@TempDir Path directory) throws IOException {
        var result = run(directory, "?mode=empty", "headphones-x");

        assertThat(result.exitCode()).isZero();
        assertThat(result.stdout()).contains("Нет доступных предложений");
    }

    @Test
    void reportsHttpFailureOnStderr(@TempDir Path directory) throws IOException {
        var result = run(directory, "?mode=500", "headphones-x");

        assertThat(result.exitCode()).isEqualTo(1);
        assertThat(result.stderr()).contains("provider-a", "500").doesNotContain("Exception");
    }

    @Test
    void rejectsUnknownProduct(@TempDir Path directory) throws IOException {
        var result = run(directory, "", "unknown");

        assertThat(result.exitCode()).isEqualTo(2);
        assertThat(result.stderr()).contains("Неизвестный товар", "unknown");
    }

    @Test
    void rejectsInvalidConfig(@TempDir Path directory) throws IOException {
        var config = Files.writeString(directory.resolve("broken.json"), "{");

        var result = CliRunner.run("--config", config.toString(), "--product", "headphones-x");

        assertThat(result.exitCode()).isEqualTo(2);
        assertThat(result.stderr()).contains("Ошибка конфигурации").doesNotContain("Exception");
    }

    @Test
    void requiresProductWhenConfigIsGiven() {
        var result = CliRunner.run("--config", "config/config.example.json");

        assertThat(result.exitCode()).isEqualTo(2);
        assertThat(result.stderr()).contains("--product");
    }

    @Test
    void helpListsBothOptions() {
        var result = CliRunner.run("--help");

        assertThat(result.exitCode()).isZero();
        assertThat(result.stdout()).contains("--config", "--product");
    }

    @Test
    void reportsInvalidProviderJson(@TempDir Path directory) throws IOException {
        var result = run(directory, "?mode=invalid-json", "headphones-x");

        assertThat(result.exitCode()).isEqualTo(1);
        assertThat(result.stderr()).contains("provider-a", "Некорректный ответ").doesNotContain("Exception");
    }

    @Test
    void reportsProviderTimeout(@TempDir Path directory) throws IOException {
        var result = run(directory, "?mode=slow", "headphones-x", 400);

        assertThat(result.exitCode()).isEqualTo(1);
        assertThat(result.stderr()).contains("provider-a", "400 мс").doesNotContain("Exception");
    }

    private static CliRunner.Result run(Path directory, String query, String product) throws IOException {
        return run(directory, query, product, 3000);
    }

    private static CliRunner.Result run(Path directory, String query, String product, int timeoutMs)
            throws IOException {
        var config = directory.resolve("product prices.json");
        Files.writeString(config, """
                {
                  "timeoutMs": %3$d, "retryCount": 0, "currency": "RUB",
                  "products": [{"id":"headphones-x","targetPriceMinor":700000}],
                  "providers": [
                    {"id":"provider-b","url":"http://localhost:%1$d/provider-b/offers"},
                    {"id":"provider-a","url":"http://localhost:%1$d/provider-a/offers%2$s"}
                  ]
                }
                """.formatted(server.getAddress().getPort(), query, timeoutMs));
        return CliRunner.run("--config", config.toString(), "--product", product);
    }

    @Test
    void acceptsCyrillicPathFromUtf8ArgumentFile(@TempDir Path directory) throws IOException {
        Files.copy(Path.of("config/config.example.json"), directory.resolve("цены товаров.json"));
        Files.writeString(directory.resolve("args.txt"), "--config \"цены товаров.json\" --product unknown");

        var result = CliRunner.run(directory, null, "@args.txt");

        assertThat(result.exitCode()).isEqualTo(2);
        assertThat(result.stderr()).contains("Неизвестный товар", "unknown");
    }
}
