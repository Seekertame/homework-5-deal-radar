package academy.dealradar.service;

import academy.dealradar.config.AppConfig;
import academy.dealradar.config.ProductConfig;
import academy.dealradar.history.PriceHistory;
import academy.dealradar.model.AlertType;
import academy.dealradar.model.RunReport;
import academy.dealradar.model.RunReport.ProductReport;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public final class PriceCheckService {
    private final OfferSearchService search;

    public PriceCheckService(OfferSearchService search) {
        this.search = search;
    }

    public RunReport check(AppConfig config, List<ProductConfig> products, PriceHistory history)
            throws InterruptedException {
        var generatedAt = Instant.now();
        var results = new ArrayList<ProductReport>();
        for (var product : products) {
            results.add(checkProduct(config, product, history, generatedAt));
        }
        return RunReport.from(generatedAt, results);
    }

    private ProductReport checkProduct(
            AppConfig config, ProductConfig product, PriceHistory history, Instant generatedAt)
            throws InterruptedException {
        var result = search.search(config, product);
        if (result.bestOffer().isEmpty()) {
            return new ProductReport(result, List.of());
        }
        var best = result.bestOffer().get();
        var previous = history.findPreviousPrice(product.id(), config.currency());
        var alerts = AlertType.evaluate(best.price(), product.targetPriceMinor(), previous);
        history.add(best, generatedAt);
        return new ProductReport(result, alerts);
    }
}
