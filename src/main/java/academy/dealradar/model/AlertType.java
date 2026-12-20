package academy.dealradar.model;

import com.fasterxml.jackson.annotation.JsonValue;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public enum AlertType {
    TARGET_PRICE_REACHED,
    PRICE_DROP;

    @JsonValue
    public String code() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static List<AlertType> evaluate(Money current, long targetPriceMinor, Optional<Money> previous) {
        var alerts = new ArrayList<AlertType>();
        if (current.amountMinor() <= targetPriceMinor) {
            alerts.add(TARGET_PRICE_REACHED);
        }
        if (previous.filter(price -> price.currency().equals(current.currency()))
                .filter(price -> current.amountMinor() < price.amountMinor())
                .isPresent()) {
            alerts.add(PRICE_DROP);
        }
        return List.copyOf(alerts);
    }
}
