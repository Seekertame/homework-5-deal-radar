package academy.dealradar.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.Nullable;

public record RunReport(Instant generatedAt, List<ProductReport> products, Status status) {
    public RunReport {
        products = List.copyOf(products);
    }

    public enum Status {
        SUCCESS,
        PARTIAL_SUCCESS,
        FAILED
    }

    public static RunReport from(Instant generatedAt, List<ProductReport> products) {
        boolean hasSuccess = false;
        boolean hasFailure = false;
        for (var product : products) {
            for (var provider : product.result().providerResults()) {
                if (provider.isSuccessful()) {
                    hasSuccess = true;
                } else {
                    hasFailure = true;
                }
            }
        }
        if (!hasSuccess) {
            return new RunReport(generatedAt, products, Status.FAILED);
        }
        return new RunReport(generatedAt, products, hasFailure ? Status.PARTIAL_SUCCESS : Status.SUCCESS);
    }

    public record ProductReport(@JsonIgnore SearchResult result, List<AlertType> alerts) {
        public ProductReport {
            alerts = List.copyOf(alerts);
        }

        @JsonProperty("productId")
        public String productId() {
            return result.productId();
        }

        @JsonProperty("offers")
        public List<Offer> offers() {
            return result.offers();
        }

        @JsonProperty("bestOffer")
        public @Nullable Offer bestOffer() {
            return result.bestOffer().orElse(null);
        }

        @JsonProperty("providerErrors")
        public List<ProviderError> providerErrors() {
            return result.providerErrors();
        }
    }
}
