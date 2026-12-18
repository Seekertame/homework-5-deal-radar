package academy.dealradar.provider;

import static academy.dealradar.provider.ProviderJson.requiredBoolean;
import static academy.dealradar.provider.ProviderJson.requiredInt;
import static academy.dealradar.provider.ProviderJson.requiredLong;
import static academy.dealradar.provider.ProviderJson.requiredText;

import academy.dealradar.model.Money;
import academy.dealradar.model.Offer;
import com.fasterxml.jackson.databind.JsonNode;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;

public final class ProviderCAdapter implements ProviderAdapter {
    @Override
    public List<Offer> parseOffers(String body, String productId, String providerId) {
        return ProviderJson.readOffers(body, providerId, root -> {
            var offers = new ArrayList<Offer>();
            for (var item : ProviderJson.requiredArray(root, "offers")) {
                offers.add(parseOffer(item, productId, providerId));
            }
            return List.copyOf(offers);
        });
    }

    private static Offer parseOffer(JsonNode item, String productId, String providerId) {
        var price = new Money(requiredLong(item, "price_rub_minor"), "RUB");
        return new Offer(
                productId,
                providerId,
                requiredText(item, "caption"),
                price,
                URI.create(requiredText(item, "deeplink")),
                requiredBoolean(item, "in_stock"),
                requiredInt(item, "delivery_days"));
    }
}
