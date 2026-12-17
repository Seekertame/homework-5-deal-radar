package academy.dealradar.cli;

import academy.dealradar.model.Money;
import academy.dealradar.model.Offer;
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

    public void printOffer(Offer offer) {
        out.println("Товар: " + offer.productId());
        out.println("Лучшее предложение: " + offer.title());
        out.println("Провайдер: " + offer.providerId());
        out.println("Цена: " + formatMoney(offer.price()));
        out.println("Доставка: " + offer.deliveryDays() + " " + dayUnit(offer.deliveryDays()));
        out.println("Ссылка: " + offer.url());
    }

    public void printNoOffers(String productId) {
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
