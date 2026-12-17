package academy.dealradar.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ConfigLoaderTest {
    private static final String CONFIG = """
            {"timeoutMs":1,"retryCount":0,"currency":"RUB",
             "products":[{"id":"x","targetPriceMinor":0}],
             "providers":[{"id":"provider-a","url":"http://localhost/offers"}]}
            """;
    private final ConfigLoader loader = new ConfigLoader();

    @Test
    void rejectsPortAbove65535(@TempDir Path directory) throws IOException {
        var json = CONFIG.replace("localhost", "localhost:99999");
        var path = Files.writeString(directory.resolve("config.json"), json);

        assertThrows(ConfigException.class, () -> loader.load(path));
    }

    @ParameterizedTest
    @ValueSource(strings = {"false", "42", "1.5"})
    void requiresTextCurrency(String value, @TempDir Path directory) throws IOException {
        var json = CONFIG.replace("\"RUB\"", value);
        var path = Files.writeString(directory.resolve("config.json"), json);

        assertThrows(ConfigException.class, () -> loader.load(path));
    }

    @Test
    void loadsExampleConfig() {
        var config = loader.load(Path.of("config/config.example.json"));

        assertThat(config.providers()).hasSize(3);
        assertThat(config.findProduct("headphones-x")).contains(new ProductConfig("headphones-x", 700_000));
        assertThat(config.timeoutMs()).isEqualTo(2000);
        assertThat(config.retryCount()).isEqualTo(2);
    }

    @Test
    void acceptsZeroTargetAndNoRetries(@TempDir Path directory) throws IOException {
        var file = Files.writeString(directory.resolve("config.json"), CONFIG);

        var config = loader.load(file);

        assertThat(config.retryCount()).isZero();
        assertThat(config.products().getFirst().targetPriceMinor()).isZero();
    }

    @Test
    void rejectsMissingFile(@TempDir Path directory) {
        var path = directory.resolve("missing.json");

        assertThrows(ConfigException.class, () -> loader.load(path));
    }

    @ParameterizedTest
    @ValueSource(strings = {"null", "-1", "1.5", "\"0\""})
    void rejectsInvalidTargetPrice(String target, @TempDir Path directory) throws IOException {
        var json = CONFIG.replace("\"targetPriceMinor\":0", "\"targetPriceMinor\":" + target);
        var path = Files.writeString(directory.resolve("config.json"), json);

        assertThrows(ConfigException.class, () -> loader.load(path));
    }

    @Test
    void rejectsMissingTargetPrice(@TempDir Path directory) throws IOException {
        var json = CONFIG.replace(",\"targetPriceMinor\":0", "");
        var path = Files.writeString(directory.resolve("config.json"), json);

        assertThrows(ConfigException.class, () -> loader.load(path));
    }

    @Test
    void rejectsDuplicateProducts(@TempDir Path directory) throws IOException {
        var json = CONFIG.replace("\"products\":[", "\"products\":[{\"id\":\"x\",\"targetPriceMinor\":1},");
        var path = Files.writeString(directory.resolve("config.json"), json);

        assertThrows(ConfigException.class, () -> loader.load(path));
    }
}
