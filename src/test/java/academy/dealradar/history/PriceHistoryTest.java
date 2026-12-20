package academy.dealradar.history;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import academy.dealradar.model.Money;
import academy.dealradar.model.Offer;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PriceHistoryTest {
    @Test
    void ignoresOtherProductsAndCurrencies(@TempDir Path directory) throws IOException {
        var file = directory.resolve("history.json");
        var history = PriceHistory.load(file);
        history.add(offer("coffee", 200, "RUB"), Instant.EPOCH.plusSeconds(1));
        history.add(offer("tea", 300, "RUB"), Instant.EPOCH.plusSeconds(2));
        history.add(offer("coffee", 400, "USD"), Instant.EPOCH.plusSeconds(3));

        assertThat(history.findPreviousPrice("coffee", "RUB")).contains(new Money(200, "RUB"));
        assertThat(history.findPreviousPrice("coffee", "EUR")).isEmpty();
    }

    @Test
    void rejectsIncompleteEntry(@TempDir Path directory) throws IOException {
        var path = Files.writeString(directory.resolve("history.json"), "[{}]");
        assertThatThrownBy(() -> PriceHistory.load(path)).isInstanceOf(IOException.class);
    }

    private static Offer offer(String product, long amount, String currency) {
        return new Offer(
                product,
                "provider-a",
                product,
                new Money(amount, currency),
                URI.create("https://example.com"),
                true,
                1);
    }
}
