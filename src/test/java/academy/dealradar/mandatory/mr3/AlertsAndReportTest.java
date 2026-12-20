package academy.dealradar.mandatory.mr3;

import static org.assertj.core.api.Assertions.assertThat;

import academy.dealradar.history.PriceHistory;
import academy.dealradar.model.AlertType;
import academy.dealradar.model.Money;
import academy.dealradar.support.PriceCheckFixture;
import java.io.IOException;
import java.nio.file.Files;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Обязательные тесты: алерты, история цен, отчёты и коды возврата. */
@DisplayName("MR3. Алерты, история, отчёты")
class AlertsAndReportTest extends PriceCheckFixture {
    @Test
    @DisplayName("Цена не выше целевой поднимает алерт target_price_reached")
    void targetPriceAlertIsRaised() {
        assertThat(AlertType.evaluate(PRICE, 739_000, Optional.empty()))
                .containsExactly(AlertType.TARGET_PRICE_REACHED);
        assertThat(AlertType.evaluate(PRICE, 740_000, Optional.empty()))
                .containsExactly(AlertType.TARGET_PRICE_REACHED);
    }

    @Test
    @DisplayName("Цена ниже предыдущей поднимает алерт price_drop")
    void priceDropAlertIsRaised() {
        var previous = new Money(749_000, "RUB");
        assertThat(AlertType.evaluate(PRICE, 700_000, Optional.of(previous))).containsExactly(AlertType.PRICE_DROP);
    }

    @Test
    @DisplayName("История цен создаётся, дополняется и отдаёт предыдущую лучшую цену")
    void priceHistoryIsPersisted() throws IOException {
        var file = directory.resolve("data/price-history.json");
        var history = PriceHistory.load(file);
        assertThat(history.findPreviousPrice("headphones-x", "RUB")).isEmpty();
        var previous = new Money(749_000, "RUB");
        history.add(offer(previous), Instant.EPOCH);
        history.save();

        var next = PriceHistory.load(file);
        assertThat(next.findPreviousPrice("headphones-x", "RUB")).contains(previous);
        next.add(offer(PRICE), Instant.EPOCH.plusSeconds(1));
        next.save();

        var saved = read("data/price-history.json");
        assertThat(saved.size()).isEqualTo(2);
        assertThat(saved.at("/0/price/amountMinor").asLong()).isEqualTo(749_000);
        assertThat(PriceHistory.load(file).findPreviousPrice("headphones-x", "RUB"))
                .contains(PRICE);
    }

    @Test
    @DisplayName("JSON-отчёт содержит все обязательные поля")
    void jsonReportIsComplete() throws IOException {
        configure(750_000, "?mode=500", "");
        assertThat(run("--product", "headphones-x").exitCode()).isZero();
        var report = read("reports/report.json");
        assertThat(Instant.parse(report.required("generatedAt").asText())).isNotNull();
        assertThat(report.required("status").asText()).isEqualTo("PARTIAL_SUCCESS");
        var product = report.required("products").required(0);
        assertThat(product.required("productId").asText()).isEqualTo("headphones-x");
        assertThat(product.required("offers").size()).isOne();
        assertThat(product.required("bestOffer")).isEqualTo(product.at("/offers/0"));
        assertThat(product.at("/bestOffer/providerId").asText()).isEqualTo("provider-b");
        assertThat(product.at("/providerErrors/0/statusCode").asInt()).isEqualTo(500);
        assertThat(product.at("/alerts/0").asText()).isEqualTo("target_price_reached");
    }

    @Test
    @DisplayName("Алерт с --notify-file: файл создан или дополнен, в нём товар, цена и провайдер")
    void notificationFileIsWritten() throws IOException {
        configure(750_000, "", "");
        var file = directory.resolve("alerts.log");
        assertThat(run("--all", "--notify-file", "alerts.log").exitCode()).isZero();
        var first = Files.readString(file);
        assertThat(first).contains("target_price_reached", "headphones-x", "7390.00 RUB", "provider-b");
        assertThat(run("--all", "--notify-file", "alerts.log").exitCode()).isZero();
        assertThat(Files.readString(file)).startsWith(first).hasLineCount(2);
    }

    @Test
    @DisplayName("Коды возврата: 0 при частичной деградации, 2 при некорректном вызове")
    void exitCodesFollowTheContract() throws IOException {
        configure(700_000, "?mode=500", "");
        assertThat(run("--product", "headphones-x").exitCode()).isZero();
        assertThat(run("--product", "headphones-x", "--all").exitCode()).isEqualTo(2);
    }
}
