package ke.apa.api.quote;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import ke.apa.api.common.RequestValidationException;
import ke.apa.api.quote.QuoteDtos.CreateQuoteRequest;
import ke.apa.api.quote.QuoteDtos.QuoteResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class QuoteService {

    private final QuoteRepository repository;
    private final Clock clock;

    public QuoteService(QuoteRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Transactional
    public QuoteResponse create(CreateQuoteRequest request) {
        Instant now = now();
        Map<String, String> errors = QuoteRules.validate(
                request.dateOfBirth(),
                request.startDate(),
                request.endDate(),
                LocalDate.ofInstant(now, QuoteRules.ZONE));
        if (!errors.isEmpty()) {
            throw new RequestValidationException(errors);
        }
        BigDecimal rate = request.region().dailyRate();
        int age = QuoteRules.ageOn(request.dateOfBirth(), request.startDate());
        BigDecimal premium = QuoteRules.premium(
                rate, QuoteRules.tripDays(request.startDate(), request.endDate()), QuoteRules.ageLoading(age));
        Quote quote = repository.save(new Quote(
                request.travellerName(),
                request.dateOfBirth(),
                request.startDate(),
                request.endDate(),
                request.region(),
                rate,
                premium,
                now));
        return QuoteResponse.from(quote, now);
    }

    @Transactional(readOnly = true)
    public QuoteResponse get(long id) {
        return QuoteResponse.from(find(id), now());
    }

    @Transactional
    public QuoteResponse purchase(long id) {
        Instant now = now();
        Quote quote = find(id);
        quote.purchase(now);
        return QuoteResponse.from(quote, now);
    }

    @Transactional
    public QuoteResponse cancel(long id) {
        Instant now = now();
        Quote quote = find(id);
        quote.cancel(now);
        return QuoteResponse.from(quote, now);
    }

    @Transactional(readOnly = true)
    public List<QuoteResponse> policies() {
        Instant now = now();
        return repository.findByStatusOrderByDecidedAtDescIdDesc(QuoteStatus.BOUGHT).stream()
                .map(quote -> QuoteResponse.from(quote, now))
                .toList();
    }

    private Quote find(long id) {
        return repository.findById(id).orElseThrow(() -> new QuoteNotFoundException(id));
    }

    /** Millisecond precision, so the instant we return matches what the database gives back later. */
    private Instant now() {
        return clock.instant().truncatedTo(ChronoUnit.MILLIS);
    }
}
