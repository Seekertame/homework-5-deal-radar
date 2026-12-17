package academy.dealradar.config;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.cfg.CoercionAction;
import com.fasterxml.jackson.databind.cfg.CoercionInputShape;
import com.fasterxml.jackson.databind.exc.ValueInstantiationException;
import com.fasterxml.jackson.databind.json.JsonMapper;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ConfigLoader {
    private final JsonMapper mapper = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_MISSING_CREATOR_PROPERTIES)
            .enable(DeserializationFeature.FAIL_ON_NULL_CREATOR_PROPERTIES)
            .enable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT)
            .disable(MapperFeature.ALLOW_COERCION_OF_SCALARS)
            .withCoercionConfig(
                    String.class,
                    config -> config.setCoercion(CoercionInputShape.Boolean, CoercionAction.Fail)
                            .setCoercion(CoercionInputShape.Integer, CoercionAction.Fail)
                            .setCoercion(CoercionInputShape.Float, CoercionAction.Fail))
            .build();

    public AppConfig load(Path path) {
        try (var input = Files.newInputStream(path)) {
            var config = mapper.readValue(input, AppConfig.class);
            if (config == null) {
                throw new ConfigException("Ожидался JSON-объект с настройками");
            }
            return config;
        } catch (ValueInstantiationException e) {
            if (e.getCause() instanceof IllegalArgumentException cause && cause.getMessage() != null) {
                throw new ConfigException(cause.getMessage(), e);
            }
            throw new ConfigException("Проверьте настройки товаров и провайдеров", e);
        } catch (JsonProcessingException e) {
            throw new ConfigException("Проверьте JSON и обязательные поля в файле " + path, e);
        } catch (IOException e) {
            throw new ConfigException("Не удалось прочитать файл " + path, e);
        }
    }
}
