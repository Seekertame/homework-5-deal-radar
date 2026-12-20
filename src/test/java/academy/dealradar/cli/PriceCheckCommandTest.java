package academy.dealradar.cli;

import static org.assertj.core.api.Assertions.assertThat;

import academy.dealradar.history.PriceHistory;
import academy.dealradar.model.Money;
import academy.dealradar.support.PriceCheckFixture;
import java.io.IOException;
import java.nio.file.Files;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class PriceCheckCommandTest extends PriceCheckFixture {
    @Test
    void checksAllProductsInConfigOrder() throws IOException {
        configure(700_000, "", "");
        var result = run("--all", "--notify-file", "alerts.log");
        assertThat(result.exitCode()).as(result.toString()).isZero();
        var report = read("reports/report.json");
        assertThat(report.required("status").asText()).isEqualTo("SUCCESS");
        assertThat(report.required("products").size()).isEqualTo(2);
        assertThat(report.at("/products/0/productId").asText()).isEqualTo("headphones-x");
        assertThat(report.at("/products/1/productId").asText()).isEqualTo("coffee-machine");
        assertThat(Files.readString(directory.resolve("reports/report.md")))
                .contains(
                        report.get("generatedAt").asText(),
                        "SUCCESS",
                        "headphones-x",
                        "coffee-machine",
                        "provider-a",
                        "provider-b");
        assertThat(directory.resolve("alerts.log")).doesNotExist();
    }

    @Test
    void failedSearchKeepsHistoryAndReportsErrors() throws IOException {
        savePreviousPrice(PRICE);
        var history = read("data/price-history.json");
        configure(700_000, "?mode=500", "?mode=500");
        assertThat(run("--all").exitCode()).isOne();
        var report = read("reports/report.json");
        assertThat(report.get("status").asText()).isEqualTo("FAILED");
        assertThat(report.at("/products/0/providerErrors").size()).isEqualTo(2);
        assertThat(report.at("/products/0/bestOffer").isNull()).isTrue();
        assertThat(read("data/price-history.json")).isEqualTo(history);
    }

    @Test
    void retriesPriceDropAfterNotificationWriteFails() throws IOException {
        savePreviousPrice(new Money(749_000, "RUB"));
        configure(739_000, "", "");
        Files.createDirectory(directory.resolve("blocked"));
        var failed = run("--product", "headphones-x", "--notify-file", "blocked");
        assertThat(failed.exitCode()).isOne();

        var retry = run("--product", "headphones-x", "--notify-file", "alerts.log");
        assertThat(retry.exitCode()).isZero();
        assertThat(Files.readString(directory.resolve("alerts.log")))
                .hasLineCount(2)
                .contains("target_price_reached", "price_drop");
    }

    @Test
    void rejectsBrokenHistoryWithoutOverwritingIt() throws IOException {
        configure(700_000, "", "");
        var history = Files.createDirectories(directory.resolve("data")).resolve("price-history.json");
        Files.writeString(history, "{");
        var result = run("--all");
        assertThat(result.exitCode()).isOne();
        assertThat(result.stderr()).contains("price-history.json").doesNotContain("Exception");
        assertThat(Files.readString(history)).isEqualTo("{");
    }

    @Test
    void rejectsNotificationPathThatWouldCorruptHistory() throws IOException {
        configure(750_000, "", "");
        var result = run("--all", "--notify-file", "data/price-history.json");
        assertThat(result.exitCode()).isEqualTo(2);
        assertThat(directory.resolve("data/price-history.json")).doesNotExist();
    }

    @Test
    void rejectsNotificationsInConfigFile() throws IOException {
        configure(750_000, "", "");
        var config = Files.readString(directory.resolve("config.json"));
        var result = run("--all", "--notify-file", "./config.json");
        assertThat(result.exitCode()).isEqualTo(2);
        assertThat(Files.readString(directory.resolve("config.json"))).isEqualTo(config);
    }

    private void savePreviousPrice(Money price) throws IOException {
        var history = PriceHistory.load(directory.resolve("data/price-history.json"));
        history.add(offer(price), Instant.EPOCH);
        history.save();
    }
}
