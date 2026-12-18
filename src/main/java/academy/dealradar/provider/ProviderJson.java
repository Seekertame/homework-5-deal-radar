package academy.dealradar.provider;

import academy.dealradar.model.Offer;
import academy.dealradar.model.ProviderError;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.json.JsonMapper;
import java.util.List;
import java.util.function.Function;

final class ProviderJson {
    private static final JsonMapper MAPPER = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .build();

    private ProviderJson() {}

    static List<Offer> readOffers(String body, String providerId, Function<JsonNode, List<Offer>> parse) {
        try {
            var root = MAPPER.readTree(body);
            if (!root.isObject()) {
                throw new IllegalArgumentException("Ожидался JSON-объект");
            }
            return parse.apply(root);
        } catch (JsonProcessingException | IllegalArgumentException e) {
            var error = new ProviderError(
                    providerId, ProviderError.ErrorType.INVALID_RESPONSE, "Некорректный ответ с предложением", null);
            throw new ProviderException(error, e);
        }
    }

    static JsonNode requiredArray(JsonNode node, String field) {
        var value = node.required(field);
        if (!value.isArray()) {
            throw new IllegalArgumentException("Ожидался массив в поле " + field);
        }
        return value;
    }

    static String requiredText(JsonNode node, String field) {
        var value = node.required(field);
        if (!value.isTextual()) {
            throw new IllegalArgumentException("Ожидалась строка в поле " + field);
        }
        return value.textValue();
    }

    static long requiredLong(JsonNode node, String field) {
        var value = node.required(field);
        if (!value.isIntegralNumber() || !value.canConvertToLong()) {
            throw new IllegalArgumentException("Ожидалось целое число в поле " + field);
        }
        return value.longValue();
    }

    static int requiredInt(JsonNode node, String field) {
        var value = node.required(field);
        if (!value.isIntegralNumber() || !value.canConvertToInt()) {
            throw new IllegalArgumentException("Ожидалось целое число в поле " + field);
        }
        return value.intValue();
    }

    static boolean requiredBoolean(JsonNode node, String field) {
        var value = node.required(field);
        if (!value.isBoolean()) {
            throw new IllegalArgumentException("Ожидалось логическое значение в поле " + field);
        }
        return value.booleanValue();
    }
}
