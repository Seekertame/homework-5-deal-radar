package academy.dealradar.cli;

import academy.dealradar.model.Money;
import academy.dealradar.model.Offer;
import academy.dealradar.model.RunReport;
import academy.dealradar.model.SearchResult;
import java.io.PrintStream;
import java.util.Locale;

public final class ConsolePrinter {
    private static final int KOPECKS_PER_RUBLE = 100;
    private static final int LAST_DIGIT_MODULUS = 10;
    private static final int LAST_TWO_DIGITS_MODULUS = 100;
    private static final int EXCEPTION_START = 11;
    private static final int EXCEPTION_END = 14;
    private static final int FEW_END = 4;

    private final PrintStream out;
    private final PrintStream err;

    public ConsolePrinter(PrintStream out, PrintStream err) {
        this.out = out;
        this.err = err;
    }

    public void printReport(RunReport report) {
        for (var product : report.products()) {
            printResult(product.result());
            for (var alert : product.alerts()) {
                out.println("Алерт: " + alert.code());
            }
        }
    }

    private void printResult(SearchResult result) {
        out.println("Товар: " + result.productId());
        for (var provider : result.providerResults()) {
            if (provider.error().isPresent()) {
                printError(provider.providerId() + ": " + provider.error().get().message());
            } else if (provider.offers().isEmpty()) {
                out.println(provider.providerId() + ": нет предложений");
            } else {
                provider.offers().forEach(this::printSummary);
            }
        }
        if (result.isSuccessful()) {
            result.bestOffer().ifPresentOrElse(this::printOffer, () -> printNoOffers(result.productId()));
        } else {
            printError("Не удалось получить данные ни от одного провайдера");
        }
    }

    private void printSummary(Offer offer) {
        var details = offer.available()
                ? "доставка " + offer.deliveryDays() + " " + dayUnit(offer.deliveryDays())
                : "нет в наличии";
        out.println(offer.providerId() + ": " + formatMoney(offer.price()) + ", " + details);
    }

    private void printOffer(Offer offer) {
        out.println();
        out.println("Лучшее предложение: " + offer.title());
        out.println("Провайдер: " + offer.providerId());
        out.println("Цена: " + formatMoney(offer.price()));
        out.println("Доставка: " + offer.deliveryDays() + " " + dayUnit(offer.deliveryDays()));
        out.println("Ссылка: " + offer.url());
    }

    private void printNoOffers(String productId) {
        out.println("Нет доступных предложений для товара " + productId);
    }

    public void printError(String message) {
        err.println(message);
    }

    private static String formatMoney(Money money) {
        var rubles = String.format(Locale.ROOT, "%,d", money.amountMinor() / KOPECKS_PER_RUBLE)
                .replace(',', ' ');
        var kopecks = money.amountMinor() % KOPECKS_PER_RUBLE;
        return String.format(Locale.ROOT, "%s,%02d %s", rubles, kopecks, money.currency());
    }

    private static String dayUnit(int days) {
        int lastTwo = days % LAST_TWO_DIGITS_MODULUS;
        if (lastTwo >= EXCEPTION_START && lastTwo <= EXCEPTION_END) {
            return "дней";
        }
        int last = days % LAST_DIGIT_MODULUS;
        if (last == 1) {
            return "день";
        }
        return last >= 2 && last <= FEW_END ? "дня" : "дней";
    }
}
