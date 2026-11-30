package ke.apa.api.quote;

import ke.apa.api.common.ConflictException;

/** A buy or cancel that the quote's current status doesn't allow. */
public class QuoteStatusConflictException extends ConflictException {

    private QuoteStatusConflictException(String message) {
        super(message);
    }

    static QuoteStatusConflictException cannotPurchase(Quote quote, QuoteStatus current) {
        String reason = switch (current) {
            case BOUGHT -> "is already bought (policy " + quote.getPolicyNumber() + ")";
            case CANCELLED -> "was cancelled";
            case EXPIRED -> "expired on " + quote.expiresAt();
            case QUOTED -> "can't be bought";
        };
        return new QuoteStatusConflictException("Quote " + quote.getId() + " " + reason);
    }

    static QuoteStatusConflictException cannotCancel(Quote quote, QuoteStatus current) {
        String reason = switch (current) {
            case BOUGHT -> "is already bought and can't be cancelled";
            case CANCELLED -> "is already cancelled";
            case QUOTED, EXPIRED -> "can't be cancelled";
        };
        return new QuoteStatusConflictException("Quote " + quote.getId() + " " + reason);
    }
}
