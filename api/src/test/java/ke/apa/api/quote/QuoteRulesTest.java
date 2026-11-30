package ke.apa.api.quote;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class QuoteRulesTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 30);
    private static final LocalDate START = LocalDate.of(2026, 12, 10);

    @Test
    void tripDaysAreInclusive() {
        assertThat(QuoteRules.tripDays(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 3)))
                .isEqualTo(3);
        assertThat(QuoteRules.tripDays(START, START.plusDays(1))).isEqualTo(2);
    }

    @Test
    void ageIsTakenOnTheStartDate() {
        LocalDate dob = START.minusYears(65);
        assertThat(QuoteRules.ageOn(dob, START)).isEqualTo(65);
        assertThat(QuoteRules.ageOn(dob.plusDays(1), START)).isEqualTo(64);
    }

    @Test
    void leapDayBirthdayCountsUpOnFirstMarchInNonLeapYears() {
        LocalDate dob = LocalDate.of(2000, 2, 29);
        assertThat(QuoteRules.ageOn(dob, LocalDate.of(2027, 2, 28))).isEqualTo(26);
        assertThat(QuoteRules.ageOn(dob, LocalDate.of(2027, 3, 1))).isEqualTo(27);
        assertThat(QuoteRules.ageOn(dob, LocalDate.of(2028, 2, 29))).isEqualTo(28);
    }

    @ParameterizedTest
    @CsvSource({"30, 1.00", "64, 1.00", "65, 1.50", "70, 1.50"})
    void ageLoadingStartsAt65(int age, String expected) {
        assertThat(QuoteRules.ageLoading(age)).isEqualByComparingTo(expected);
    }

    @ParameterizedTest(name = "{0} {1} days age {2} -> {3}")
    @CsvSource({
        "AFRICA, 2, 30, 300.00",
        "EUROPE, 10, 64, 3500.00",
        "EUROPE, 10, 65, 5250.00",
        "WORLDWIDE, 365, 70, 328500.00",
    })
    void premiumMatchesContractTable(Region region, int days, int age, String expected) {
        BigDecimal premium = QuoteRules.premium(region.dailyRate(), days, QuoteRules.ageLoading(age));
        assertThat(premium).isEqualByComparingTo(expected);
        assertThat(premium.scale()).isEqualTo(2);
    }

    @Test
    void premiumForSomeoneTurning65TheDayAfterStartHasNoLoading() {
        LocalDate dob = START.plusDays(1).minusYears(65);
        int age = QuoteRules.ageOn(dob, START);
        assertThat(QuoteRules.premium(Region.EUROPE.dailyRate(), 10, QuoteRules.ageLoading(age)))
                .isEqualByComparingTo("3500.00");
    }

    @Test
    void premiumRoundsHalfUp() {
        assertThat(QuoteRules.premium(new BigDecimal("0.01"), 1, new BigDecimal("1.5")))
                .isEqualByComparingTo("0.02");
    }

    @Test
    void validInputHasNoErrors() {
        assertThat(QuoteRules.validate(TODAY.minusDays(1), TODAY, TODAY.plusDays(1), TODAY))
                .isEmpty();
    }

    @Test
    void dateOfBirthMustBeInThePast() {
        assertThat(QuoteRules.validate(TODAY, START, START.plusDays(1), TODAY)).containsOnlyKeys("dateOfBirth");
        assertThat(QuoteRules.validate(TODAY.minusDays(1), START, START.plusDays(1), TODAY))
                .isEmpty();
    }

    @Test
    void ageOnStartDateIsAtMost120() {
        assertThat(QuoteRules.validate(START.minusYears(120), START, START.plusDays(1), TODAY))
                .isEmpty();
        assertThat(QuoteRules.validate(START.minusYears(121), START, START.plusDays(1), TODAY))
                .containsOnlyKeys("dateOfBirth");
    }

    @Test
    void startDateIsTodayOrLater() {
        LocalDate dob = LocalDate.of(1990, 1, 1);
        assertThat(QuoteRules.validate(dob, TODAY, TODAY.plusDays(1), TODAY)).isEmpty();
        assertThat(QuoteRules.validate(dob, TODAY.minusDays(1), TODAY, TODAY)).containsOnlyKeys("startDate");
    }

    @Test
    void endDateIsStrictlyAfterStart() {
        LocalDate dob = LocalDate.of(1990, 1, 1);
        assertThat(QuoteRules.validate(dob, START, START.minusDays(1), TODAY)).containsOnlyKeys("endDate");
        assertThat(QuoteRules.validate(dob, START, START, TODAY)).containsOnlyKeys("endDate");
        assertThat(QuoteRules.validate(dob, START, START.plusDays(1), TODAY)).isEmpty();
    }

    @Test
    void tripIsAtMost365Days() {
        LocalDate dob = LocalDate.of(1990, 1, 1);
        assertThat(QuoteRules.validate(dob, START, START.plusDays(364), TODAY)).isEmpty();
        assertThat(QuoteRules.validate(dob, START, START.plusDays(365), TODAY)).containsOnlyKeys("endDate");
    }
}
