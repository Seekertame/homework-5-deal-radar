package academy.dealradar.service;

import static org.assertj.core.api.Assertions.assertThat;

import academy.dealradar.config.ConfigLoader;
import academy.dealradar.history.PriceHistory;
import academy.dealradar.model.RunReport;
import academy.dealradar.notification.FileNotifier;
import academy.dealradar.provider.ProviderAAdapter;
import academy.dealradar.provider.ProviderBAdapter;
import academy.dealradar.provider.ProviderClient;
import academy.dealradar.support.PriceCheckFixture;
import java.io.IOException;
import java.net.http.HttpClient;
import java.nio.file.Files;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.Test;

class PriceCheckServiceTest extends PriceCheckFixture {
    @Test
    void emptyResponsesDoNotChangeHistoryOrRaiseAlerts() throws IOException, InterruptedException {
        configure(750_000, "?mode=empty", "?mode=empty");
        var history = PriceHistory.load(directory.resolve("history.json"));
        history.add(offer(PRICE), Instant.EPOCH);
        history.save();

        var report = checkAll(history);

        assertThat(report.status()).isEqualTo(RunReport.Status.SUCCESS);
        for (var product : report.products()) {
            assertThat(product.bestOffer()).isNull();
            assertThat(product.alerts()).isEmpty();
        }
        assertThat(read("history.json").size()).isOne();
        assertThat(history.findPreviousPrice("headphones-x", "RUB")).contains(PRICE);
    }

    @Test
    void keepsAvailableProductWhenAnotherIsUnknownToAllProviders() throws IOException, InterruptedException {
        configure(740_000, "", "", "unknown");
        var history = PriceHistory.load(directory.resolve("history.json"));
        var report = checkAll(history);

        assertThat(report.status()).isEqualTo(RunReport.Status.PARTIAL_SUCCESS);
        assertThat(report.products().getFirst().offers()).hasSize(2);
        assertThat(report.products().getLast().providerErrors()).hasSize(2);
        assertThat(read("history.json").size()).isOne();
        var log = directory.resolve("alerts.log");
        FileNotifier.append(log, report);
        assertThat(Files.readString(log))
                .hasLineCount(1)
                .contains("headphones-x")
                .doesNotContain("unknown");
    }

    private RunReport checkAll(PriceHistory history) throws IOException, InterruptedException {
        var config = new ConfigLoader().load(directory.resolve("config.json"));
        try (var http = HttpClient.newHttpClient();
                var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var search = new OfferSearchService(
                    new ProviderClient(http),
                    Map.of("provider-a", new ProviderAAdapter(), "provider-b", new ProviderBAdapter()),
                    new OfferSelector(),
                    executor);
            var report = new PriceCheckService(search).check(config, config.products(), history);
            history.save();
            return report;
        }
    }
}
