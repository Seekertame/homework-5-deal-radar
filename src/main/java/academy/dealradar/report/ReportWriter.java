package academy.dealradar.report;

import academy.dealradar.model.Offer;
import academy.dealradar.model.RunReport;
import academy.dealradar.model.RunReport.ProductReport;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ReportWriter {
    private static final JsonMapper MAPPER = JsonMapper.builder()
            .addModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .build();

    public static final Path JSON_FILE = Path.of("reports", "report.json");
    public static final Path MARKDOWN_FILE = Path.of("reports", "report.md");

    private ReportWriter() {}

    public static void write(RunReport report) throws IOException {
        Files.createDirectories(JSON_FILE.getParent());
        Files.writeString(JSON_FILE, MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(report));
        Files.writeString(MARKDOWN_FILE, markdown(report));
    }

    private static String markdown(RunReport report) {
        var text = new StringBuilder("# Deal Radar\n\n");
        text.append("Время запуска: ").append(report.generatedAt()).append("\n\n");
        text.append("Статус: ").append(report.status()).append("\n");
        for (var product : report.products()) {
            appendProduct(text, product);
        }
        return text.toString();
    }

    private static void appendProduct(StringBuilder text, ProductReport product) {
        text.append("\n## ").append(product.productId()).append("\n\n");
        text.append("| Провайдер | Цена | Доставка, дней | Результат |\n|---|---:|---:|---|\n");
        for (var provider : product.result().providerResults()) {
            if (provider.offers().isEmpty()) {
                var message = provider.error().map(error -> error.message()).orElse("Нет предложений");
                text.append("| %s | | | %s |\n".formatted(provider.providerId(), message));
            }
            for (var offer : provider.offers()) {
                text.append("| %s | %s | %d | %s |\n"
                        .formatted(
                                offer.providerId(),
                                offer.price().format(),
                                offer.deliveryDays(),
                                offer.available() ? "В наличии" : "Нет в наличии"));
            }
        }
        var best = product.bestOffer();
        text.append("\nЛучшее предложение: ")
                .append(best == null ? "нет" : describe(best))
                .append("\n");
        for (var alert : product.alerts()) {
            text.append("\nАлерт: ").append(alert.code()).append("\n");
        }
    }

    private static String describe(Offer offer) {
        return offer.providerId() + ", " + offer.price().format();
    }
}
