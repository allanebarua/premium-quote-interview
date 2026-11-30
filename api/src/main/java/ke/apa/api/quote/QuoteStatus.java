package ke.apa.api.quote;

/**
 * Quote lifecycle. {@code EXPIRED} is never stored: it is how a stored {@code QUOTED} quote is
 * reported once its buying window has closed.
 */
public enum QuoteStatus {
    QUOTED,
    BOUGHT,
    CANCELLED,
    EXPIRED;

    public boolean canMoveTo(QuoteStatus target) {
        return switch (this) {
            case QUOTED -> target == BOUGHT || target == CANCELLED;
            case EXPIRED -> target == CANCELLED;
            case BOUGHT, CANCELLED -> false;
        };
    }
}
