package ke.apa.api.quote;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.Period;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Pricing and date rules from the contract, as pure functions so they can be tested without Spring.
 *
 * <p>Trip days are inclusive (1 Dec to 3 Dec is 3 days); age is whole years on the start date.
 */
public final class QuoteRules {

    public static final ZoneId ZONE = ZoneId.of("Africa/Nairobi");
    public static final String CURRENCY = "KES";
    public static final Duration VALIDITY = Duration.ofDays(7);
    public static final int MAX_TRIP_DAYS = 365;
    public static final int MAX_AGE = 120;
    public static final int SENIOR_AGE = 65;

    static final BigDecimal STANDARD_LOADING = new BigDecimal("1.00");
    static final BigDecimal SENIOR_LOADING = new BigDecimal("1.50");

    private QuoteRules() {}

    public static int tripDays(LocalDate startDate, LocalDate endDate) {
        return Math.toIntExact(ChronoUnit.DAYS.between(startDate, endDate) + 1);
    }

    /** Whole years; someone born on 29 Feb only gains a year on 1 Mar in non-leap years. */
    public static int ageOn(LocalDate dateOfBirth, LocalDate date) {
        return Period.between(dateOfBirth, date).getYears();
    }

    public static BigDecimal ageLoading(int age) {
        return age >= SENIOR_AGE ? SENIOR_LOADING : STANDARD_LOADING;
    }

    public static BigDecimal premium(BigDecimal dailyRate, int tripDays, BigDecimal ageLoading) {
        return dailyRate
                .multiply(BigDecimal.valueOf(tripDays))
                .multiply(ageLoading)
                .setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Rules that need "today" or more than one field. Cross-field failures are reported on
     * {@code endDate} (trip) or {@code dateOfBirth} (age) so the form can highlight one input.
     */
    public static Map<String, String> validate(
            LocalDate dateOfBirth, LocalDate startDate, LocalDate endDate, LocalDate today) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (!dateOfBirth.isBefore(today)) {
            errors.put("dateOfBirth", "Date of birth must be in the past");
        } else if (ageOn(dateOfBirth, startDate) > MAX_AGE) {
            errors.put("dateOfBirth", "Traveller must be " + MAX_AGE + " or younger on the start date");
        }
        if (startDate.isBefore(today)) {
            errors.put("startDate", "Start date can't be in the past");
        }
        if (!endDate.isAfter(startDate)) {
            errors.put("endDate", "End date must be after the start date");
        } else if (tripDays(startDate, endDate) > MAX_TRIP_DAYS) {
            errors.put("endDate", "Trip can't be longer than " + MAX_TRIP_DAYS + " days");
        }
        return errors;
    }
}
