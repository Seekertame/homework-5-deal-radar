package academy.dealradar.cli;

import academy.dealradar.config.AppConfig;
import academy.dealradar.config.ConfigException;
import academy.dealradar.config.ConfigLoader;
import academy.dealradar.config.ProductConfig;
import academy.dealradar.history.PriceHistory;
import academy.dealradar.model.RunReport;
import academy.dealradar.notification.FileNotifier;
import academy.dealradar.report.ReportWriter;
import academy.dealradar.service.PriceCheckService;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.Callable;
import org.jspecify.annotations.Nullable;
import picocli.CommandLine.Command;
import picocli.CommandLine.ExitCode;
import picocli.CommandLine.Option;

@Command(
        name = "deal-radar",
        description = "Поиск лучшей цены на товар",
        mixinStandardHelpOptions = true,
        version = "Deal Radar 1.0.0")
public final class DealRadarCommand implements Callable<Integer> {
    private static final Path HISTORY_FILE = Path.of("data", "price-history.json");

    @Option(names = "--config", required = true, paramLabel = "<файл>", description = "Путь к JSON-конфигурации")
    private @Nullable Path configPath;

    @Option(names = "--product", paramLabel = "<id>", description = "Идентификатор товара")
    private @Nullable String productId;

    @Option(names = "--all", description = "Проверить все товары из конфигурации")
    private boolean all;

    @Option(names = "--notify-file", paramLabel = "<файл>", description = "Файл для записи уведомлений")
    private @Nullable Path notifyFile;

    private final ConfigLoader loader;
    private final PriceCheckService checks;
    private final ConsolePrinter printer;

    public DealRadarCommand(ConfigLoader loader, PriceCheckService checks, ConsolePrinter printer) {
        this.loader = loader;
        this.checks = checks;
        this.printer = printer;
    }

    @Override
    public Integer call() {
        boolean noMode = !all && productId == null;
        boolean bothModes = all && productId != null;
        if (configPath == null || noMode || bothModes) {
            printer.printError("Укажите --config и один режим поиска: --product <id> или --all");
            return ExitCode.USAGE;
        }
        try {
            if (conflictingPaths(configPath, notifyFile)) {
                printer.printError("Для конфигурации, уведомлений, истории и отчётов нужны разные файлы");
                return ExitCode.USAGE;
            }
            var config = loader.load(configPath);
            var products = selectProducts(config);
            if (products.isEmpty()) {
                printer.printError("Неизвестный товар: " + productId);
                return ExitCode.USAGE;
            }
            var history = PriceHistory.load(HISTORY_FILE);
            var report = checks.check(config, products, history);
            printer.printReport(report);
            saveResults(report, history);
            return report.status() == RunReport.Status.FAILED ? ExitCode.SOFTWARE : ExitCode.OK;
        } catch (IOException e) {
            printer.printError("Ошибка работы с файлом: " + e.getMessage());
            return ExitCode.SOFTWARE;
        } catch (ConfigException e) {
            printer.printError("Ошибка конфигурации: " + e.getMessage());
            return ExitCode.USAGE;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            printer.printError("Поиск прерван");
            return ExitCode.SOFTWARE;
        }
    }

    private List<ProductConfig> selectProducts(AppConfig config) {
        if (productId == null) {
            return config.products();
        }
        return config.findProduct(productId).stream().toList();
    }

    private void saveResults(RunReport report, PriceHistory history) throws IOException {
        ReportWriter.write(report);
        if (notifyFile != null) {
            FileNotifier.append(notifyFile, report);
        }
        // При ошибке записи уведомления повторный запуск должен снова обнаружить снижение цены.
        history.save();
    }

    private static boolean conflictingPaths(Path config, @Nullable Path notifications) throws IOException {
        for (var output : List.of(HISTORY_FILE, ReportWriter.JSON_FILE, ReportWriter.MARKDOWN_FILE)) {
            if (sameFile(config, output) || (notifications != null && sameFile(notifications, output))) {
                return true;
            }
        }
        return notifications != null && sameFile(config, notifications);
    }

    private static boolean sameFile(Path first, Path second) throws IOException {
        return first.toAbsolutePath().normalize().equals(second.toAbsolutePath().normalize())
                || (Files.exists(first) && Files.exists(second) && Files.isSameFile(first, second));
    }
}
