package academy.dealradar.provider;

import static academy.dealradar.provider.ProviderJson.requiredBoolean;
import static academy.dealradar.provider.ProviderJson.requiredInt;
import static academy.dealradar.provider.ProviderJson.requiredLong;
import static academy.dealradar.provider.ProviderJson.requiredText;

import academy.dealradar.model.Money;
import academy.dealradar.model.Offer;
import com.fasterxml.jackson.databind.JsonNode;
import java.net.URI;
import java.util.List;

public final class ProviderAAdapter implements ProviderAdapter {
    @Override
    public List<Offer> parseOffers(String body, String productId, String providerId) {
        return ProviderJson.readOffers(
                body,
                providerId,
                root -> root.isEmpty() ? List.of() : List.of(parseOffer(root, productId, providerId)));
    }

    private static Offer parseOffer(JsonNode item, String productId, String providerId) {
        var price = new Money(requiredLong(item, "price"), requiredText(item, "currency"));
        return new Offer(
                productId,
                providerId,
                requiredText(item, "title"),
                price,
                URI.create(requiredText(item, "link")),
                requiredBoolean(item, "inStock"),
                requiredInt(item, "deliveryDays"));
    }
}
