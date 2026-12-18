package academy.dealradar.service;

import academy.dealradar.config.AppConfig;
import academy.dealradar.config.ConfigException;
import academy.dealradar.config.ProductConfig;
import academy.dealradar.config.ProviderConfig;
import academy.dealradar.model.ProviderResult;
import academy.dealradar.model.SearchResult;
import academy.dealradar.provider.ProviderAdapter;
import academy.dealradar.provider.ProviderClient;
import academy.dealradar.provider.ProviderException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;

public final class OfferSearchService {
    private final ProviderClient client;
    private final Map<String, ProviderAdapter> adapters;
    private final OfferSelector selector;
    private final ExecutorService executor;

    public OfferSearchService(
            ProviderClient client,
            Map<String, ProviderAdapter> adapters,
            OfferSelector selector,
            ExecutorService executor) {
        this.client = client;
        this.adapters = Map.copyOf(adapters);
        this.selector = selector;
        this.executor = executor;
    }

    public SearchResult search(AppConfig config, ProductConfig product) throws InterruptedException {
        var tasks = new ArrayList<Callable<ProviderResult>>();
        for (var provider : config.providers()) {
            var adapter = adapters.get(provider.id());
            if (adapter == null) {
                throw new ConfigException("Неизвестный провайдер: " + provider.id());
            }
            tasks.add(() -> queryProvider(provider, adapter, product.id(), config));
        }

        var results = queryProviders(tasks);
        var offers =
                results.stream().flatMap(result -> result.offers().stream()).toList();
        return new SearchResult(product.id(), results, selector.selectBest(offers, config.currency()));
    }

    private List<ProviderResult> queryProviders(List<Callable<ProviderResult>> tasks) throws InterruptedException {
        var results = new ArrayList<ProviderResult>();
        for (var future : executor.invokeAll(tasks)) {
            try {
                results.add(future.get());
            } catch (ExecutionException e) {
                throw new IllegalStateException("Не удалось выполнить поиск", e.getCause());
            }
        }
        return results;
    }

    private ProviderResult queryProvider(
            ProviderConfig provider, ProviderAdapter adapter, String productId, AppConfig config)
            throws InterruptedException {
        try {
            var body = client.fetchOffers(provider, productId, config.timeoutMs(), config.retryCount());
            return ProviderResult.success(provider.id(), adapter.parseOffers(body, productId, provider.id()));
        } catch (ProviderException e) {
            return ProviderResult.failure(e.error());
        }
    }
}
