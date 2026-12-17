package academy.dealradar.service;

import academy.dealradar.model.Offer;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class OfferSelector {
    public Optional<Offer> selectBest(List<Offer> offers, String currency) {
        return offers.stream()
                .filter(Offer::available)
                .filter(offer -> currency.equals(offer.price().currency()))
                .min(Comparator.comparingLong(offer -> offer.price().amountMinor()));
    }
}
