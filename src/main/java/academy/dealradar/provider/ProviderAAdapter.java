package academy.dealradar.provider;

import academy.dealradar.model.Money;
import academy.dealradar.model.Offer;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.json.JsonMapper;
import java.net.URI;
import java.util.List;

public final class ProviderAAdapter {
    private final JsonMapper mapper = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .build();

    public List<Offer> parseOffers(String body, String productId, String providerId) {
        try {
            var response = mapper.readTree(body);
            if (!response.isObject()) {
                throw new ProviderException(providerId, "Ожидался JSON-объект");
            }
            if (response.isEmpty()) {
                return List.of();
            }
            return List.of(parseOffer(response, productId, providerId));
        } catch (JsonProcessingException | IllegalArgumentException e) {
            throw new ProviderException(providerId, "Некорректный ответ с предложением", e);
        }
    }

    private static Offer parseOffer(JsonNode response, String productId, String providerId) {
        var price = response.required("price");
        var delivery = response.required("deliveryDays");
        var stock = response.required("inStock");
        if (!price.isIntegralNumber() || !price.canConvertToLong()) {
            throw new IllegalArgumentException("Цена должна быть целым числом копеек");
        }
        if (!delivery.isIntegralNumber() || !delivery.canConvertToInt() || !stock.isBoolean()) {
            throw new IllegalArgumentException("Проверьте срок доставки и наличие товара");
        }
        return new Offer(
                productId,
                providerId,
                text(response, "title"),
                new Money(price.longValue(), text(response, "currency")),
                URI.create(text(response, "link")),
                stock.booleanValue(),
                delivery.intValue());
    }

    private static String text(JsonNode response, String field) {
        var value = response.required(field);
        if (!value.isTextual()) {
            throw new IllegalArgumentException("Ожидалась строка в поле " + field);
        }
        return value.textValue();
    }
}
