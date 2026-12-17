package academy.dealradar.config;

import java.util.List;
import java.util.Optional;

public record AppConfig(
        int timeoutMs, int retryCount, String currency, List<ProviderConfig> providers, List<ProductConfig> products) {
    public AppConfig {
        if (timeoutMs <= 0) {
            throw new IllegalArgumentException("timeoutMs должен быть больше нуля");
        }
        if (retryCount < 0) {
            throw new IllegalArgumentException("retryCount не может быть отрицательным");
        }
        if (currency == null || currency.isBlank()) {
            throw new IllegalArgumentException("Не указана валюта");
        }
        if (providers == null || providers.isEmpty() || products == null || products.isEmpty()) {
            throw new IllegalArgumentException("Укажите хотя бы один товар и одного провайдера");
        }
        providers = List.copyOf(providers);
        products = List.copyOf(products);
        if (providers.stream().map(ProviderConfig::id).distinct().count() != providers.size()) {
            throw new IllegalArgumentException("Повторяется id провайдера");
        }
        if (products.stream().map(ProductConfig::id).distinct().count() != products.size()) {
            throw new IllegalArgumentException("Повторяется id товара");
        }
    }

    public Optional<ProductConfig> findProduct(String productId) {
        return products.stream()
                .filter(product -> product.id().equals(productId))
                .findFirst();
    }

    public Optional<ProviderConfig> findProvider(String providerId) {
        return providers.stream()
                .filter(provider -> provider.id().equals(providerId))
                .findFirst();
    }
}
