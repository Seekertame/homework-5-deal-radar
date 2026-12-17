package academy.dealradar.service;

import academy.dealradar.config.AppConfig;
import academy.dealradar.config.ConfigException;
import academy.dealradar.config.ProductConfig;
import academy.dealradar.model.Offer;
import academy.dealradar.provider.ProviderAAdapter;
import academy.dealradar.provider.ProviderClient;
import java.util.Optional;

public final class OfferSearchService {
    private static final String PROVIDER_ID = "provider-a";

    private final ProviderClient client;
    private final ProviderAAdapter adapter;
    private final OfferSelector selector;

    public OfferSearchService(ProviderClient client, ProviderAAdapter adapter, OfferSelector selector) {
        this.client = client;
        this.adapter = adapter;
        this.selector = selector;
    }

    public Optional<Offer> findBestOffer(AppConfig config, ProductConfig product) {
        var provider = config.findProvider(PROVIDER_ID)
                .orElseThrow(() -> new ConfigException("Добавьте провайдера " + PROVIDER_ID));
        var body = client.fetchOffers(provider, product.id(), config.timeoutMs());
        var offers = adapter.parseOffers(body, product.id(), provider.id());
        return selector.selectBest(offers, config.currency());
    }
}
