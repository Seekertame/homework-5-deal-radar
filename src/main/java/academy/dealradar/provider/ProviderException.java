package academy.dealradar.provider;

public final class ProviderException extends RuntimeException {
    public ProviderException(String providerId, String message) {
        super(providerId + ": " + message);
    }

    public ProviderException(String providerId, String message, Throwable cause) {
        super(providerId + ": " + message, cause);
    }
}
