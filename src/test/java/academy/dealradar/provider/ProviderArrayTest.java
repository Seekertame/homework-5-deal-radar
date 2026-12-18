package academy.dealradar.provider;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import academy.dealradar.model.Offer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ProviderArrayTest {
    private final ProviderBAdapter b = new ProviderBAdapter();
    private final ProviderCAdapter c = new ProviderCAdapter();

    @Test
    void emptyArraysAreValidResponses() {
        assertThat(b.parseOffers("{\"items\":[]}", "x", "provider-b")).isEmpty();
        assertThat(c.parseOffers("{\"offers\":[]}", "x", "provider-c")).isEmpty();
    }

    @Test
    void readsEveryItemFromB() {
        var json = """
                {"items":[
                  {"name":"Один","cost":{"amount":9,"currencyCode":"RUB"},"shipping":{"days":2},
                   "available":true,"url":"https://example.com/1"},
                  {"name":"Два","cost":{"amount":8,"currencyCode":"RUB"},"shipping":{"days":3},
                   "available":true,"url":"https://example.com/2"}]}
                """;

        assertThat(b.parseOffers(json, "x", "provider-b"))
                .extracting(Offer::title)
                .containsExactly("Один", "Два");
    }

    @Test
    void readsEveryOfferFromC() {
        var json = """
                {"offers":[
                  {"caption":"Один","price_rub_minor":8,"delivery_days":2,"in_stock":true,"deeplink":"https://example.com/1"},
                  {"caption":"Два","price_rub_minor":0,"delivery_days":3,"in_stock":false,"deeplink":"https://example.com/2"}]}
                """;

        assertThat(c.parseOffers(json, "x", "provider-c"))
                .extracting(Offer::available)
                .containsExactly(true, false);
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"items\":null}", "{\"items\":{}}", "{\"items\":[{}]}"})
    void rejectsMissingItemsOrCost(String json) {
        assertThrows(ProviderException.class, () -> b.parseOffers(json, "x", "provider-b"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"\"true\"", "0", "null"})
    void rejectsNonBooleanStock(String stock) {
        var json = """
                {"offers":[{"caption":"Товар","price_rub_minor":8,"delivery_days":2,
                "in_stock":%s,"deeplink":"https://example.com/1"}]}
                """.formatted(stock);

        assertThrows(ProviderException.class, () -> c.parseOffers(json, "x", "provider-c"));
    }
}
