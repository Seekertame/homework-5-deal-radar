package academy.dealradar.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import academy.dealradar.model.Money;
import academy.dealradar.model.Offer;
import java.net.URI;
import java.util.List;
import org.junit.jupiter.api.Test;

class OfferSelectorTest {
    private final OfferSelector selector = new OfferSelector();

    @Test
    void selectsCheapestAvailableOfferInRequestedCurrency() {
        var cheapest = offer(new Money(3_000_000_000L, "RUB"), true);
        var offers = List.of(
                offer(new Money(1, "RUB"), false),
                offer(new Money(2, "USD"), true),
                offer(new Money(4_000_000_000L, "RUB"), true),
                cheapest);

        assertThat(selector.selectBest(offers, "RUB")).contains(cheapest);
    }

    @Test
    void returnsEmptyWhenNothingIsInStock() {
        var unavailable = offer(new Money(100, "RUB"), false);

        assertThat(selector.selectBest(List.of(unavailable), "RUB")).isEmpty();
    }

    @Test
    void rejectsOfferWithoutPrice() {
        assertThrows(IllegalArgumentException.class, () -> offer(null, true));
    }

    private static Offer offer(Money price, boolean available) {
        return new Offer("x", "provider-a", "Наушники", price, URI.create("https://example.com/x"), available, 2);
    }
}
