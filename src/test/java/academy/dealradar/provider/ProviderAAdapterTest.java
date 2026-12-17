package academy.dealradar.provider;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import academy.dealradar.model.Money;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ProviderAAdapterTest {
    private static final String RESPONSE = """
        {"title":"Наушники","price":0,"currency":"RUB","inStock":false,
         "deliveryDays":0,"link":"https://example.com/x"}
        """;
    private final ProviderAAdapter adapter = new ProviderAAdapter();

    @Test
    void keepsFreeOfferEvenWhenOutOfStock() {
        var offers = adapter.parseOffers(RESPONSE, "x", "provider-a");

        assertThat(offers).hasSize(1);
        assertThat(offers.getFirst().price()).isEqualTo(new Money(0, "RUB"));
        assertThat(offers.getFirst().available()).isFalse();
    }

    @Test
    void emptyObjectMeansNoOffers() {
        assertThat(adapter.parseOffers("{}", "x", "provider-a")).isEmpty();
    }

    @Test
    void missingPriceIsNotFree() {
        var response = RESPONSE.replace("\"price\":0,", "");

        assertThrows(ProviderException.class, () -> adapter.parseOffers(response, "x", "provider-a"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"null", "-1", "0.5", "9223372036854775808", "\"0\""})
    void rejectsInvalidPrice(String price) {
        var response = RESPONSE.replace("\"price\":0", "\"price\":" + price);

        assertThrows(ProviderException.class, () -> adapter.parseOffers(response, "x", "provider-a"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{", "null", "[]", "{} {}"})
    void rejectsInvalidResponse(String body) {
        assertThrows(ProviderException.class, () -> adapter.parseOffers(body, "x", "provider-a"));
    }
}
