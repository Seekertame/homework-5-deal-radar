package academy.dealradar.provider;

import academy.dealradar.config.ProviderConfig;
import academy.dealradar.model.ProviderError;
import academy.dealradar.model.ProviderError.ErrorType;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public final class ProviderClient {
    private static final int TOO_MANY_REQUESTS = 429;
    private static final int LAST_SERVER_ERROR = 599;
    private final HttpClient http;

    public ProviderClient(HttpClient http) {
        this.http = http;
    }

    public String fetchOffers(ProviderConfig provider, String productId, int timeoutMs, int retryCount)
            throws InterruptedException {
        var request =
                HttpRequest.newBuilder(buildUri(provider.url(), productId)).build();
        for (int retries = 0; ; retries++) {
            var response = sendOnce(request, provider.id(), timeoutMs);
            int status = response.statusCode();
            if (status == HttpURLConnection.HTTP_OK) {
                return response.body();
            }
            if (!isRetryable(status) || retries >= retryCount) {
                var message = "HTTP " + status + ", число попыток: " + (retries + 1L);
                throw new ProviderException(
                        new ProviderError(provider.id(), ErrorType.HTTP_ERROR, message, status), null);
            }
        }
    }

    private static boolean isRetryable(int status) {
        return status == TOO_MANY_REQUESTS
                || (status >= HttpURLConnection.HTTP_INTERNAL_ERROR && status <= LAST_SERVER_ERROR);
    }

    private HttpResponse<String> sendOnce(HttpRequest request, String providerId, int timeoutMs)
            throws InterruptedException {
        // В JDK 25 таймаут HttpRequest не охватывает чтение тела ответа.
        var pending = http.sendAsync(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        try {
            return pending.get(timeoutMs, TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            pending.cancel(true);
            var error = new ProviderError(providerId, ErrorType.TIMEOUT, "Нет ответа за " + timeoutMs + " мс", null);
            throw new ProviderException(error, e);
        } catch (InterruptedException e) {
            pending.cancel(true);
            throw e;
        } catch (ExecutionException e) {
            var error = new ProviderError(
                    providerId, ErrorType.NETWORK_ERROR, "Не удалось получить ответ от сервера", null);
            throw new ProviderException(error, e.getCause());
        }
    }

    private static URI buildUri(URI baseUri, String productId) {
        var separator = baseUri.getRawQuery() == null ? "?" : "&";
        return URI.create(baseUri + separator + "product=" + URLEncoder.encode(productId, StandardCharsets.UTF_8));
    }
}
