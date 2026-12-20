package academy.dealradar.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class AlertTypeTest {
    private static final Money CURRENT = new Money(700_000, "RUB");

    @Test
    void equalPriceIsNotADrop() {
        assertThat(AlertType.evaluate(CURRENT, 700_000, Optional.of(CURRENT)))
                .containsExactly(AlertType.TARGET_PRICE_REACHED);
    }

    @Test
    void increaseAboveTargetProducesNoAlerts() {
        var previous = new Money(699_999, "RUB");
        assertThat(AlertType.evaluate(CURRENT, 699_999, Optional.of(previous))).isEmpty();
    }

    @Test
    void priceInAnotherCurrencyIsNotComparable() {
        var previous = new Money(800_000, "USD");
        assertThat(AlertType.evaluate(CURRENT, 699_999, Optional.of(previous))).isEmpty();
    }
}
