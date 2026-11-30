package ke.apa.api.quote;

import ke.apa.api.common.NotFoundException;

public class QuoteNotFoundException extends NotFoundException {

    public QuoteNotFoundException(long id) {
        super("Quote " + id + " not found");
    }
}
