package academy.dealradar;

import academy.dealradar.cli.ConsolePrinter;
import academy.dealradar.cli.DealRadarCommand;
import academy.dealradar.config.ConfigLoader;
import academy.dealradar.provider.ProviderAAdapter;
import academy.dealradar.provider.ProviderClient;
import academy.dealradar.service.OfferSearchService;
import academy.dealradar.service.OfferSelector;
import java.net.http.HttpClient;
import picocli.CommandLine;

/** Точка входа в Deal Radar. */
public final class Main {

    private Main() {}

    public static void main(String[] args) {
        int exitCode;
        try (var http = HttpClient.newHttpClient()) {
            var search = new OfferSearchService(new ProviderClient(http), new ProviderAAdapter(), new OfferSelector());
            var printer = new ConsolePrinter(System.out, System.err);
            var command = new DealRadarCommand(new ConfigLoader(), search, printer);
            exitCode = new CommandLine(command).execute(args.length == 0 ? new String[] {"--help"} : args);
        }
        System.exit(exitCode);
    }
}
