package academy.dealradar.mandatory.mr2;

import static org.assertj.core.api.Assertions.assertThat;

import academy.dealradar.model.Money;
import academy.dealradar.model.Offer;
import academy.dealradar.service.OfferSelector;
import java.net.URI;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Обязательные тесты: выбор лучшего предложения. */
@DisplayName("MR2. Выбор лучшего предложения")
class OfferSelectionTest {
    private final OfferSelector selector = new OfferSelector();

    @Test
    @DisplayName("Выбирается минимальная цена")
    void cheapestOfferWins() {
        var cheap = offer("provider-b", 739_000, 5, true);
        var fast = offer("provider-a", 749_000, 2, true);

        assertThat(selector.selectBest(List.of(fast, cheap), "RUB")).contains(cheap);
    }

    @Test
    @DisplayName("При равной цене выигрывает меньший срок доставки")
    void deliveryBreaksPriceTie() {
        var slow = offer("provider-b", 739_000, 5, true);
        var fast = offer("provider-c", 739_000, 3, true);

        assertThat(selector.selectBest(List.of(slow, fast), "RUB")).contains(fast);
    }

    @Test
    @DisplayName("При полном равенстве выигрывает лексикографически меньший providerId")
    void providerIdBreaksFullTie() {
        var a = offer("provider-a", 3_490_000, 3, true);
        var b = offer("provider-b", 3_490_000, 3, true);

        assertThat(selector.selectBest(List.of(b, a), "RUB")).contains(a);
        assertThat(selector.selectBest(List.of(a, b), "RUB")).contains(a);
    }

    @Test
    @DisplayName("Недоступные офферы не участвуют в выборе")
    void unavailableOffersAreIgnored() {
        var unavailable = offer("provider-c", 12_100_000, 1, false);
        var available = offer("provider-b", 12_490_000, 10, true);

        assertThat(selector.selectBest(List.of(unavailable, available), "RUB")).contains(available);
    }

    private static Offer offer(String provider, long price, int days, boolean available) {
        return new Offer(
                "x", provider, "Товар", new Money(price, "RUB"), URI.create("https://example.com/x"), available, days);
    }
}
