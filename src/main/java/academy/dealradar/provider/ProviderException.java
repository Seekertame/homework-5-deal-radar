package academy.dealradar.provider;

import academy.dealradar.model.ProviderError;
import org.jspecify.annotations.Nullable;

public final class ProviderException extends RuntimeException {
    private final ProviderError error;

    public ProviderException(ProviderError error, @Nullable Throwable cause) {
        super(error.providerId() + ": " + error.message(), cause);
        this.error = error;
    }

    public ProviderError error() {
        return error;
    }
}
