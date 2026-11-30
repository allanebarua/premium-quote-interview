package ke.apa.api.quote;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class QuoteStatusTest {

    @ParameterizedTest(name = "{0} -> {1}: {2}")
    @CsvSource({
        "QUOTED, BOUGHT, true",
        "QUOTED, CANCELLED, true",
        "QUOTED, EXPIRED, false",
        "QUOTED, QUOTED, false",
        "EXPIRED, CANCELLED, true",
        "EXPIRED, BOUGHT, false",
        "EXPIRED, QUOTED, false",
        "BOUGHT, CANCELLED, false",
        "BOUGHT, BOUGHT, false",
        "BOUGHT, QUOTED, false",
        "CANCELLED, BOUGHT, false",
        "CANCELLED, CANCELLED, false",
        "CANCELLED, QUOTED, false",
    })
    void transitions(QuoteStatus from, QuoteStatus to, boolean allowed) {
        assertThat(from.canMoveTo(to)).isEqualTo(allowed);
    }
}
