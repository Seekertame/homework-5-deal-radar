package academy.dealradar.provider;

import academy.dealradar.model.Offer;
import java.util.List;

public interface ProviderAdapter {
    List<Offer> parseOffers(String body, String productId, String providerId);
}
