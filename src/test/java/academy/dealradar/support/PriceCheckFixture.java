package academy.dealradar.support;

import academy.dealradar.mock.MockPartnerServer;
import academy.dealradar.model.Money;
import academy.dealradar.model.Offer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.io.TempDir;

public abstract class PriceCheckFixture {
    protected static final Money PRICE = new Money(739_000, "RUB");
    private HttpServer server;

    @TempDir
    protected Path directory;

    @AfterEach
    protected void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    protected static Offer offer(Money price) {
        return new Offer("headphones-x", "provider-a", "Наушники", price, URI.create("https://example.com"), true, 2);
    }

    protected JsonNode read(String filename) throws IOException {
        return new ObjectMapper().readTree(Files.readString(directory.resolve(filename)));
    }

    protected CliRunner.Result run(String... args) {
        var command = new ArrayList<>(List.of("--config", "config.json"));
        command.addAll(List.of(args));
        return CliRunner.run(directory, null, command.toArray(String[]::new));
    }

    protected void configure(long target, String modeA, String modeB) throws IOException {
        configure(target, modeA, modeB, "coffee-machine");
    }

    protected void configure(long target, String modeA, String modeB, String secondProduct) throws IOException {
        server = MockPartnerServer.start(0);
        Files.writeString(directory.resolve("config.json"), """
            {
              "timeoutMs": 3000, "retryCount": 0, "currency": "RUB",
              "products": [{"id":"headphones-x","targetPriceMinor":%1$d}, {"id":"%5$s","targetPriceMinor":1}],
              "providers": [
                {"id":"provider-a","url":"http://localhost:%2$d/provider-a/offers%3$s"},
                {"id":"provider-b","url":"http://localhost:%2$d/provider-b/offers%4$s"}
              ]
            }
            """.formatted(
                        target, server.getAddress().getPort(), modeA, modeB, secondProduct));
    }
}
