package academy.dealradar.model;

import java.math.BigDecimal;

public record Money(long amountMinor, String currency) {
    public Money {
        if (amountMinor < 0) {
            throw new IllegalArgumentException("Цена не может быть отрицательной");
        }
        if (currency == null || currency.isBlank()) {
            throw new IllegalArgumentException("Не указана валюта");
        }
    }

    public String format() {
        return BigDecimal.valueOf(amountMinor, 2).toPlainString() + " " + currency;
    }
}
