package academy.dealradar.mandatory.mr2;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import academy.dealradar.model.Money;
import academy.dealradar.model.Offer;
import academy.dealradar.provider.ProviderAAdapter;
import academy.dealradar.provider.ProviderBAdapter;
import academy.dealradar.provider.ProviderCAdapter;
import academy.dealradar.provider.ProviderException;
import java.net.URI;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Обязательные тесты: адаптеры под три формата партнёров. */
@DisplayName("MR2. Адаптеры форматов")
class AdapterTest {
    private static final String PRODUCT = "headphones-x";

    @Test
    @DisplayName("Формат провайдера A превращается в Offer")
    void adapterAProducesOffer() {
        var json = """
                {"title":"Наушники","price":749000,"currency":"RUB","inStock":true,
                 "deliveryDays":2,"link":"https://example.com/a"}
                """;

        var offers = new ProviderAAdapter().parseOffers(json, PRODUCT, "provider-a");

        assertThat(offers)
                .containsExactly(new Offer(
                        PRODUCT,
                        "provider-a",
                        "Наушники",
                        new Money(749_000, "RUB"),
                        URI.create("https://example.com/a"),
                        true,
                        2));
    }

    @Test
    @DisplayName("Формат провайдера B превращается в Offer")
    void adapterBProducesOffer() {
        var json = """
                {"items":[{"name":"Наушники","cost":{"amount":739000,"currencyCode":"USD"},
                "shipping":{"days":5},"available":false,"url":"https://example.com/b"}]}
                """;

        var offers = new ProviderBAdapter().parseOffers(json, PRODUCT, "provider-b");

        assertThat(offers)
                .containsExactly(new Offer(
                        PRODUCT,
                        "provider-b",
                        "Наушники",
                        new Money(739_000, "USD"),
                        URI.create("https://example.com/b"),
                        false,
                        5));
    }

    @Test
    @DisplayName("Формат провайдера C превращается в Offer")
    void adapterCProducesOffer() {
        var json = """
                {"offers":[{"caption":"Наушники","price_rub_minor":739000,"in_stock":true,
                "delivery_days":3,"deeplink":"https://example.com/c"}]}
                """;

        var offers = new ProviderCAdapter().parseOffers(json, PRODUCT, "provider-c");

        assertThat(offers)
                .containsExactly(new Offer(
                        PRODUCT,
                        "provider-c",
                        "Наушники",
                        new Money(739_000, "RUB"),
                        URI.create("https://example.com/c"),
                        true,
                        3));
    }

    @Test
    @DisplayName("Битый JSON от провайдера не роняет программу")
    void invalidJsonDoesNotCrash() {
        var adapter = new ProviderBAdapter();

        var exception = assertThrows(ProviderException.class, () -> adapter.parseOffers("{", PRODUCT, "provider-b"));

        assertThat(exception.getMessage()).contains("provider-b");
    }
}
