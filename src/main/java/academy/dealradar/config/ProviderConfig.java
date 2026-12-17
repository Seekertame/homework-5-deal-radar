package academy.dealradar.config;

import java.net.URI;

public record ProviderConfig(String id, URI url) {
    private static final int MAX_PORT = 65_535;

    public ProviderConfig {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Не указан id провайдера");
        }
        if (url == null
                || url.getHost() == null
                || url.getPort() > MAX_PORT
                || url.getPort() == 0
                || url.getFragment() != null
                || !("http".equalsIgnoreCase(url.getScheme()) || "https".equalsIgnoreCase(url.getScheme()))) {
            throw new IllegalArgumentException("Проверьте HTTP-адрес провайдера " + id);
        }
    }
}
