package academy.dealradar.model;

import org.jspecify.annotations.Nullable;

public record ProviderError(
        String providerId,
        ErrorType type,
        String message,
        @Nullable Integer statusCode) {
    public enum ErrorType {
        TIMEOUT,
        HTTP_ERROR,
        NETWORK_ERROR,
        INVALID_RESPONSE
    }
}
