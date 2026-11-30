package ke.apa.api.quote;

import java.time.Clock;
import java.time.LocalDate;
import ke.apa.api.quote.QuoteDtos.CreateQuoteRequest;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Four demo quotes, created through the service so they obey the same rules as real ones. Trip
 * dates are relative to today so the seed never falls into the past.
 */
@Component
public class QuoteSeeder implements CommandLineRunner {

    private final QuoteService service;
    private final QuoteRepository repository;
    private final Clock clock;

    public QuoteSeeder(QuoteService service, QuoteRepository repository, Clock clock) {
        this.service = service;
        this.repository = repository;
        this.clock = clock;
    }

    @Override
    public void run(String... args) {
        if (repository.count() > 0) {
            return;
        }
        LocalDate today = LocalDate.ofInstant(clock.instant(), QuoteRules.ZONE);

        service.create(new CreateQuoteRequest(
                "Brian Otieno", LocalDate.of(1994, 7, 22), today.plusDays(21), today.plusDays(27), Region.AFRICA));
        service.create(new CreateQuoteRequest(
                "Wanjiru Kamau", LocalDate.of(1958, 3, 14), today.plusDays(10), today.plusDays(19), Region.EUROPE));

        long achieng = service.create(new CreateQuoteRequest(
                        "Achieng Odhiambo",
                        LocalDate.of(1987, 11, 5),
                        today.plusDays(30),
                        today.plusDays(44),
                        Region.WORLDWIDE))
                .id();
        long kipchoge = service.create(new CreateQuoteRequest(
                        "Kipchoge Mutai",
                        LocalDate.of(1979, 2, 18),
                        today.plusDays(5),
                        today.plusDays(12),
                        Region.EUROPE))
                .id();
        service.purchase(achieng);
        service.purchase(kipchoge);
    }
}
