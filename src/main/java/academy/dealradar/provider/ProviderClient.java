package academy.dealradar.provider;

import academy.dealradar.config.ProviderConfig;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

public final class ProviderClient {
    private final HttpClient http;

    public ProviderClient(HttpClient http) {
        this.http = http;
    }

    public String fetchOffers(ProviderConfig provider, String productId, int timeoutMs) {
        var request = HttpRequest.newBuilder(buildUri(provider.url(), productId))
                .timeout(Duration.ofMillis(timeoutMs))
                .build();
        try {
            var response = http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != HttpURLConnection.HTTP_OK) {
                throw new ProviderException(provider.id(), "HTTP " + response.statusCode());
            }
            return response.body();
        } catch (HttpTimeoutException e) {
            throw new ProviderException(provider.id(), "Нет ответа за " + timeoutMs + " мс", e);
        } catch (IOException e) {
            throw new ProviderException(provider.id(), "Не удалось получить ответ от сервера", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ProviderException(provider.id(), "Запрос прерван", e);
        }
    }

    private static URI buildUri(URI baseUri, String productId) {
        var separator = baseUri.getRawQuery() == null ? "?" : "&";
        return URI.create(baseUri + separator + "product=" + URLEncoder.encode(productId, StandardCharsets.UTF_8));
    }
}
