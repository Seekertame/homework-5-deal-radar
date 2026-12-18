package academy.dealradar.mandatory.mr1;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import academy.dealradar.config.AppConfig;
import academy.dealradar.config.ProductConfig;
import academy.dealradar.config.ProviderConfig;
import academy.dealradar.mock.MockPartnerServer;
import academy.dealradar.model.Money;
import academy.dealradar.model.Offer;
import academy.dealradar.provider.ProviderAAdapter;
import academy.dealradar.provider.ProviderClient;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Обязательные тесты: конфиг и первый провайдер. */
@DisplayName("MR1. Конфиг и один провайдер")
class ConfigAndProviderTest {
    private static final List<ProductConfig> PRODUCTS = List.of(new ProductConfig("headphones-x", 700_000));
    private static final List<ProviderConfig> PROVIDERS =
            List.of(new ProviderConfig("provider-a", URI.create("http://localhost/provider-a/offers")));

    @Test
    @DisplayName("Пустой список товаров или провайдеров отклоняется")
    void emptyProductsOrProvidersAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new AppConfig(2000, 0, "RUB", PROVIDERS, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new AppConfig(2000, 0, "RUB", List.of(), PRODUCTS));
    }

    @Test
    @DisplayName("timeoutMs <= 0 и retryCount < 0 отклоняются")
    void invalidTimeoutOrRetryIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new AppConfig(0, 0, "RUB", PROVIDERS, PRODUCTS));
        assertThrows(IllegalArgumentException.class, () -> new AppConfig(-1, 0, "RUB", PROVIDERS, PRODUCTS));
        assertThrows(IllegalArgumentException.class, () -> new AppConfig(2000, -1, "RUB", PROVIDERS, PRODUCTS));
    }

    @Test
    @DisplayName("Отрицательная цена и пустая валюта отклоняются")
    void invalidMoneyIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Money(-1, "RUB"));
        assertThrows(IllegalArgumentException.class, () -> new Money(100, ""));
        assertThrows(IllegalArgumentException.class, () -> new Money(100, "  "));
        assertThrows(IllegalArgumentException.class, () -> new Money(100, null));
    }

    @Test
    @DisplayName("Запрос к одному провайдеру выполняется, ответ превращается в Offer")
    void singleProviderResponseBecomesOffer() throws IOException, InterruptedException {
        var server = MockPartnerServer.start(0);
        try (var http = HttpClient.newHttpClient()) {
            var url = URI.create("http://localhost:" + server.getAddress().getPort() + "/provider-a/offers");
            var provider = new ProviderConfig("provider-a", url);
            var body = new ProviderClient(http).fetchOffers(provider, "headphones-x", 3000, 0);
            var offers = new ProviderAAdapter().parseOffers(body, "headphones-x", provider.id());

            assertThat(offers)
                    .containsExactly(new Offer(
                            "headphones-x",
                            "provider-a",
                            "Наушники X (a)",
                            new Money(749_000, "RUB"),
                            URI.create("https://partner-a.example/headphones-x"),
                            true,
                            2));
        } finally {
            server.stop(0);
        }
    }
}
