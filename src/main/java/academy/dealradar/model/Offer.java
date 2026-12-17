package academy.dealradar.model;

import java.net.URI;

public record Offer(
        String productId, String providerId, String title, Money price, URI url, boolean available, int deliveryDays) {
    public Offer {
        if (price == null) {
            throw new IllegalArgumentException("В предложении нет цены");
        }
        if (productId == null || productId.isBlank() || providerId == null || providerId.isBlank()) {
            throw new IllegalArgumentException("В предложении не указан товар или провайдер");
        }
        if (title == null || title.isBlank() || url == null || url.getHost() == null) {
            throw new IllegalArgumentException("В предложении нет названия или ссылки на товар");
        }
        if (deliveryDays < 0) {
            throw new IllegalArgumentException("Срок доставки не может быть отрицательным");
        }
    }
}
