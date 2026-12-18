package academy.dealradar.model;

import java.util.List;
import java.util.Optional;

public record SearchResult(String productId, List<ProviderResult> providerResults, Optional<Offer> bestOffer) {
    public SearchResult {
        providerResults = List.copyOf(providerResults);
    }

    public List<Offer> offers() {
        return providerResults.stream()
                .flatMap(result -> result.offers().stream())
                .toList();
    }

    public List<ProviderError> providerErrors() {
        return providerResults.stream()
                .flatMap(result -> result.error().stream())
                .toList();
    }

    public boolean isSuccessful() {
        return providerResults.stream().anyMatch(ProviderResult::isSuccessful);
    }
}
