package academy.dealradar.model;

public record Money(long amountMinor, String currency) {
    public Money {
        if (amountMinor < 0) {
            throw new IllegalArgumentException("Цена не может быть отрицательной");
        }
        if (currency == null || currency.isBlank()) {
            throw new IllegalArgumentException("Не указана валюта");
        }
    }
}
