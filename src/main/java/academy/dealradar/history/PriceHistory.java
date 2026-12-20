package academy.dealradar.history;

import academy.dealradar.model.Money;
import academy.dealradar.model.Offer;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

public final class PriceHistory {
    private static final JsonMapper MAPPER = JsonMapper.builder()
            .addModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .disable(MapperFeature.ALLOW_COERCION_OF_SCALARS)
            .disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT)
            .enable(DeserializationFeature.FAIL_ON_MISSING_CREATOR_PROPERTIES)
            .enable(DeserializationFeature.FAIL_ON_NULL_CREATOR_PROPERTIES)
            .enable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .build();

    private record Entry(String productId, Money price, String providerId, Instant checkedAt) {}

    private final Path file;
    private final List<Entry> entries = new ArrayList<>();
    private boolean changed;

    private PriceHistory(Path file) {
        this.file = file;
    }

    public static PriceHistory load(Path file) throws IOException {
        var history = new PriceHistory(file);
        if (Files.notExists(file)) {
            return history;
        }
        try {
            var saved = MAPPER.readValue(Files.readString(file), Entry[].class);
            if (saved == null) {
                throw new IOException("Ожидался список цен");
            }
            for (var entry : saved) {
                history.entries.add(validate(entry));
            }
            return history;
        } catch (IOException e) {
            throw new IOException("Не удалось прочитать историю цен из " + file, e);
        }
    }

    private static Entry validate(@Nullable Entry entry) throws IOException {
        if (entry == null || entry.productId().isBlank() || entry.providerId().isBlank()) {
            throw new IOException("Некорректная запись истории");
        }
        return entry;
    }

    public Optional<Money> findPreviousPrice(String productId, String currency) {
        for (var entry : entries.reversed()) {
            if (entry.productId().equals(productId) && entry.price().currency().equals(currency)) {
                return Optional.of(entry.price());
            }
        }
        return Optional.empty();
    }

    public void add(Offer offer, Instant checkedAt) {
        entries.add(new Entry(offer.productId(), offer.price(), offer.providerId(), checkedAt));
        changed = true;
    }

    public void save() throws IOException {
        if (!changed) {
            return;
        }
        var directory = Files.createDirectories(file.toAbsolutePath().getParent());
        var temp = Files.createTempFile(directory, "prices-", ".tmp");
        try {
            Files.writeString(temp, MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(entries));
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            changed = false;
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
