package academy.dealradar.notification;

import academy.dealradar.model.RunReport;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

public final class FileNotifier {
    private FileNotifier() {}

    public static void append(Path file, RunReport report) throws IOException {
        var lines = new StringBuilder();
        for (var product : report.products()) {
            var best = product.bestOffer();
            if (best == null) {
                continue;
            }
            for (var alert : product.alerts()) {
                lines.append("%s %s %s %s %s\n"
                        .formatted(
                                report.generatedAt(),
                                alert.code(),
                                product.productId(),
                                best.price().format(),
                                best.providerId()));
            }
        }
        if (!lines.isEmpty()) {
            Files.writeString(file, lines, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        }
    }
}
