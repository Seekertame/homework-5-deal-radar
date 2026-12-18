package academy.dealradar.service;

import academy.dealradar.model.Offer;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class OfferSelector {
    private static final Comparator<Offer> BEST_FIRST = Comparator.comparingLong(
                    (Offer offer) -> offer.price().amountMinor())
            .thenComparingInt(Offer::deliveryDays)
            .thenComparing(Offer::providerId);

    public Optional<Offer> selectBest(List<Offer> offers, String currency) {
        return offers.stream()
                .filter(Offer::available)
                .filter(offer -> currency.equals(offer.price().currency()))
                .min(BEST_FIRST);
    }
}
