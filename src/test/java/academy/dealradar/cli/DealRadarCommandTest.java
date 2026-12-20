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
    void selectsCheaperProviderBEvenWhenListedFirst(@TempDir Path directory) throws IOException {
        var result = runWithBoth(directory, "");

        assertThat(result.exitCode()).as(result.toString()).isZero();
        assertThat(result.stdout())
                .contains(
                        "Провайдер: provider-b",
                        "Наушники X (b)",
                        "7 390,00 RUB",
                        "5 дней",
                        "https://partner-b.example/headphones-x");
        assertThat(result.stderr()).isEmpty();
    }

    @Test
    void returnsOfferAndReportsFailureOfAnotherProvider(@TempDir Path directory) throws IOException {
        var result = runWithBoth(directory, "?mode=500");

        assertThat(result.exitCode()).isZero();
        assertThat(result.stdout()).contains("Провайдер: provider-b");
        assertThat(result.stderr()).contains("provider-a", "500");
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

        var result = CliRunner.run(directory, null, "--config", config.toString(), "--product", "headphones-x");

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
        var result = run(directory, "?mode=slow", "headphones-x", 400, "");

        assertThat(result.exitCode()).isEqualTo(1);
        assertThat(result.stderr()).contains("provider-a", "400 мс").doesNotContain("Exception");
    }

    private static CliRunner.Result run(Path directory, String query, String product) throws IOException {
        return run(directory, query, product, 3000, "");
    }

    private static CliRunner.Result runWithBoth(Path directory, String query) throws IOException {
        var providerB = """
                {"id":"provider-b","url":"http://localhost:%d/provider-b/offers"},
                """.formatted(server.getAddress().getPort());
        return run(directory, query, "headphones-x", 3000, providerB);
    }

    private static CliRunner.Result run(Path directory, String query, String product, int timeoutMs, String providerB)
            throws IOException {
        var config = directory.resolve("product prices.json");
        Files.writeString(config, """
                {
                  "timeoutMs": %3$d, "retryCount": 0, "currency": "RUB",
                  "products": [{"id":"headphones-x","targetPriceMinor":700000}],
                  "providers": [
                    %4$s
                    {"id":"provider-a","url":"http://localhost:%1$d/provider-a/offers%2$s"}
                  ]
                }
                """.formatted(server.getAddress().getPort(), query, timeoutMs, providerB));
        return CliRunner.run(directory, null, "--config", config.toString(), "--product", product);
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
