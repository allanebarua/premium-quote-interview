package ke.apa.api.quote;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public final class QuoteDtos {

    private QuoteDtos() {}

    /**
     * Field-level rules only. Rules that depend on today's date or on several fields live in
     * {@link QuoteRules#validate}. The name is trimmed here so the length limit applies to the trimmed value.
     */
    public record CreateQuoteRequest(
            @NotBlank(message = "Enter the traveller's full name")
            @Size(max = 100, message = "Name must be at most 100 characters")
            String travellerName,

            @NotNull(message = "Date of birth is required") LocalDate dateOfBirth,
            @NotNull(message = "Start date is required") LocalDate startDate,
            @NotNull(message = "End date is required") LocalDate endDate,
            @NotNull(message = "Region is required") Region region) {

        public CreateQuoteRequest {
            travellerName = travellerName == null ? null : travellerName.strip();
        }
    }

    public record QuoteResponse(
            long id,
            String travellerName,
            LocalDate dateOfBirth,
            LocalDate startDate,
            LocalDate endDate,
            Region region,
            BigDecimal regionRate,
            int tripDays,
            int travellerAge,
            BigDecimal ageLoading,
            BigDecimal premium,
            String currency,
            QuoteStatus status,
            Instant createdAt,
            Instant expiresAt,
            Instant decidedAt,
            String policyNumber) {

        static QuoteResponse from(Quote quote, Instant now) {
            int age = QuoteRules.ageOn(quote.getDateOfBirth(), quote.getStartDate());
            return new QuoteResponse(
                    quote.getId(),
                    quote.getTravellerName(),
                    quote.getDateOfBirth(),
                    quote.getStartDate(),
                    quote.getEndDate(),
                    quote.getRegion(),
                    quote.getRegionRate(),
                    QuoteRules.tripDays(quote.getStartDate(), quote.getEndDate()),
                    age,
                    QuoteRules.ageLoading(age),
                    quote.getPremium(),
                    QuoteRules.CURRENCY,
                    quote.statusAt(now),
                    quote.getCreatedAt(),
                    quote.expiresAt(),
                    quote.getDecidedAt(),
                    quote.getPolicyNumber());
        }
    }
}
