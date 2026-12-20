package academy.dealradar;

import academy.dealradar.cli.ConsolePrinter;
import academy.dealradar.cli.DealRadarCommand;
import academy.dealradar.config.ConfigLoader;
import academy.dealradar.provider.ProviderAAdapter;
import academy.dealradar.provider.ProviderAdapter;
import academy.dealradar.provider.ProviderBAdapter;
import academy.dealradar.provider.ProviderCAdapter;
import academy.dealradar.provider.ProviderClient;
import academy.dealradar.service.OfferSearchService;
import academy.dealradar.service.OfferSelector;
import academy.dealradar.service.PriceCheckService;
import java.net.http.HttpClient;
import java.util.Map;
import java.util.concurrent.Executors;
import picocli.CommandLine;

/** Точка входа в Deal Radar. */
public final class Main {

    private Main() {}

    public static void main(String[] args) {
        int exitCode;
        Map<String, ProviderAdapter> adapters = Map.of(
                "provider-a", new ProviderAAdapter(),
                "provider-b", new ProviderBAdapter(),
                "provider-c", new ProviderCAdapter());
        try (var http = HttpClient.newHttpClient();
                var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var search = new OfferSearchService(new ProviderClient(http), adapters, new OfferSelector(), executor);
            var printer = new ConsolePrinter(System.out, System.err);
            var checks = new PriceCheckService(search);
            var command = new DealRadarCommand(new ConfigLoader(), checks, printer);
            exitCode = new CommandLine(command).execute(args.length == 0 ? new String[] {"--help"} : args);
        }
        System.exit(exitCode);
    }
}
