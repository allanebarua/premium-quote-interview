package ke.apa.api.quote;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class QuoteTest {

    private static final Instant CREATED = Instant.parse("2026-11-30T09:00:00Z");

    private static Quote quote() {
        return new Quote(
                "Wanjiru Kamau",
                LocalDate.of(1958, 3, 14),
                LocalDate.of(2026, 12, 10),
                LocalDate.of(2026, 12, 19),
                Region.EUROPE,
                new BigDecimal("350.00"),
                new BigDecimal("5250.00"),
                CREATED);
    }

    @Test
    void expiresSevenDaysAfterCreation() {
        assertThat(quote().expiresAt()).isEqualTo(Instant.parse("2026-12-07T09:00:00Z"));
    }

    @Test
    void readsAsExpiredFromExactlySevenDays() {
        Quote quote = quote();
        assertThat(quote.statusAt(CREATED.plus(Duration.ofDays(7)).minusSeconds(1)))
                .isEqualTo(QuoteStatus.QUOTED);
        assertThat(quote.statusAt(CREATED.plus(Duration.ofDays(7)))).isEqualTo(QuoteStatus.EXPIRED);
        assertThat(quote.statusAt(CREATED.plus(Duration.ofDays(8)))).isEqualTo(QuoteStatus.EXPIRED);
    }

    @Test
    void cannotPurchaseOnceExpired() {
        Quote quote = quote();
        assertThatThrownBy(() -> quote.purchase(CREATED.plus(Duration.ofDays(7))))
                .isInstanceOf(QuoteStatusConflictException.class)
                .hasMessageContaining("expired on 2026-12-07T09:00:00Z");
        assertThat(quote.getStatus()).isEqualTo(QuoteStatus.QUOTED);
    }

    @Test
    void expiredQuoteCanBeCancelled() {
        Quote quote = quote();
        Instant now = CREATED.plus(Duration.ofDays(8));
        quote.cancel(now);
        assertThat(quote.getStatus()).isEqualTo(QuoteStatus.CANCELLED);
        assertThat(quote.getDecidedAt()).isEqualTo(now);
        assertThat(quote.statusAt(now)).isEqualTo(QuoteStatus.CANCELLED);
    }

    @Test
    void cancelledQuoteCannotBeCancelledOrBought() {
        Quote quote = quote();
        quote.cancel(CREATED);
        assertThatThrownBy(() -> quote.cancel(CREATED))
                .isInstanceOf(QuoteStatusConflictException.class)
                .hasMessageContaining("already cancelled");
        assertThatThrownBy(() -> quote.purchase(CREATED))
                .isInstanceOf(QuoteStatusConflictException.class)
                .hasMessageContaining("cancelled");
    }

    @Test
    void policyNumberUsesPurchaseYearInNairobi() {
        assertThat(Quote.policyNumberFor(42, Instant.parse("2026-06-01T10:00:00Z")))
                .isEqualTo("TRV-2026-42");
        // 21:30 UTC on 31 Dec is already 00:30 on 1 Jan in Nairobi (UTC+3).
        assertThat(Quote.policyNumberFor(42, Instant.parse("2026-12-31T21:30:00Z")))
                .isEqualTo("TRV-2027-42");
        assertThat(Quote.policyNumberFor(42, Instant.parse("2026-12-31T20:59:59Z")))
                .isEqualTo("TRV-2026-42");
    }
}
