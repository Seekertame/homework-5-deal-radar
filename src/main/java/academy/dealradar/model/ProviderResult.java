package academy.dealradar.model;

import java.util.List;
import java.util.Optional;

public record ProviderResult(String providerId, List<Offer> offers, Optional<ProviderError> error) {
    public ProviderResult {
        offers = List.copyOf(offers);
        if (error.isPresent() && !offers.isEmpty()) {
            throw new IllegalArgumentException("При ошибке провайдера список предложений должен быть пуст");
        }
    }

    public static ProviderResult success(String providerId, List<Offer> offers) {
        return new ProviderResult(providerId, offers, Optional.empty());
    }

    public static ProviderResult failure(ProviderError error) {
        return new ProviderResult(error.providerId(), List.of(), Optional.of(error));
    }

    public boolean isSuccessful() {
        return error.isEmpty();
    }
}
