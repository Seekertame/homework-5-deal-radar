package academy.dealradar.cli;

import academy.dealradar.config.ConfigException;
import academy.dealradar.config.ConfigLoader;
import academy.dealradar.provider.ProviderException;
import academy.dealradar.service.OfferSearchService;
import java.nio.file.Path;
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
    @Option(names = "--config", required = true, paramLabel = "<файл>", description = "Путь к JSON-конфигурации")
    private @Nullable Path configPath;

    @Option(names = "--product", required = true, paramLabel = "<id>", description = "Идентификатор товара")
    private @Nullable String productId;

    private final ConfigLoader loader;
    private final OfferSearchService search;
    private final ConsolePrinter printer;

    public DealRadarCommand(ConfigLoader loader, OfferSearchService search, ConsolePrinter printer) {
        this.loader = loader;
        this.search = search;
        this.printer = printer;
    }

    @Override
    public Integer call() {
        if (configPath == null || productId == null) {
            printer.printError("Укажите --config и --product");
            return ExitCode.USAGE;
        }
        try {
            var config = loader.load(configPath);
            var product = config.findProduct(productId);
            if (product.isEmpty()) {
                printer.printError("Неизвестный товар: " + productId);
                return ExitCode.USAGE;
            }
            var selectedProduct = product.get();
            var best = search.findBestOffer(config, selectedProduct);
            best.ifPresentOrElse(printer::printOffer, () -> printer.printNoOffers(selectedProduct.id()));
            return ExitCode.OK;
        } catch (ConfigException e) {
            printer.printError("Ошибка конфигурации: " + e.getMessage());
            return ExitCode.USAGE;
        } catch (ProviderException e) {
            printer.printError("Ошибка провайдера " + e.getMessage());
            return ExitCode.SOFTWARE;
        }
    }
}
