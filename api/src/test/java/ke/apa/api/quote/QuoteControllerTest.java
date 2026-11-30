package ke.apa.api.quote;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@Import(QuoteControllerTest.ClockConfig.class)
class QuoteControllerTest {

    /** 12:00 in Nairobi, so "today" is 2026-11-30 there. */
    private static final Instant NOW = Instant.parse("2026-11-30T09:00:00Z");

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 30);

    @TestConfiguration
    static class ClockConfig {
        @Bean
        @Primary
        MutableClock testClock() {
            return new MutableClock(NOW);
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MutableClock clock;

    @Autowired
    private QuoteRepository repository;

    @BeforeEach
    void reset() {
        clock.set(NOW);
        repository.deleteAll();
    }

    private ResultActions create(String json) throws Exception {
        return mockMvc.perform(
                post("/api/quotes").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions create(String name, LocalDate dob, LocalDate start, LocalDate end, String region)
            throws Exception {
        return create("""
                {"travellerName": "%s", "dateOfBirth": "%s", "startDate": "%s", "endDate": "%s", "region": "%s"}
                """.formatted(name, dob, start, end, region));
    }

    private ResultActions createValid(LocalDate dob, LocalDate start, LocalDate end) throws Exception {
        return create("Brian Otieno", dob, start, end, "AFRICA");
    }

    private long createdId() throws Exception {
        String body = createValid(LocalDate.of(1990, 5, 1), TODAY.plusDays(10), TODAY.plusDays(19))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    private ResultActions purchase(long id) throws Exception {
        return mockMvc.perform(post("/api/quotes/{id}/purchase", id));
    }

    private ResultActions cancel(long id) throws Exception {
        return mockMvc.perform(post("/api/quotes/{id}/cancel", id));
    }

    private static void expectFieldError(ResultActions result, String field) throws Exception {
        result.andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors." + field).isString())
                .andExpect(jsonPath("$.requestId").exists());
    }

    // POST /api/quotes

    @Test
    void createReturnsPricedQuoteWithLocation() throws Exception {
        create("""
                        {
                          "travellerName": "  Wanjiru Kamau  ",
                          "dateOfBirth": "1958-03-14",
                          "startDate": "2026-12-10",
                          "endDate": "2026-12-19",
                          "region": "EUROPE"
                        }
                        """)
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/quotes/")))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.travellerName").value("Wanjiru Kamau"))
                .andExpect(jsonPath("$.dateOfBirth").value("1958-03-14"))
                .andExpect(jsonPath("$.startDate").value("2026-12-10"))
                .andExpect(jsonPath("$.endDate").value("2026-12-19"))
                .andExpect(jsonPath("$.region").value("EUROPE"))
                .andExpect(jsonPath("$.regionRate").value(350.00))
                .andExpect(jsonPath("$.tripDays").value(10))
                .andExpect(jsonPath("$.travellerAge").value(68))
                .andExpect(jsonPath("$.ageLoading").value(1.50))
                .andExpect(jsonPath("$.premium").value(5250.00))
                .andExpect(jsonPath("$.currency").value("KES"))
                .andExpect(jsonPath("$.status").value("QUOTED"))
                .andExpect(jsonPath("$.createdAt").value("2026-11-30T09:00:00Z"))
                .andExpect(jsonPath("$.expiresAt").value("2026-12-07T09:00:00Z"))
                .andExpect(jsonPath("$.decidedAt").doesNotExist())
                .andExpect(jsonPath("$.policyNumber").doesNotExist());
    }

    @Test
    void locationPointsAtTheCreatedQuote() throws Exception {
        String location = createValid(LocalDate.of(1990, 5, 1), TODAY, TODAY.plusDays(1))
                .andReturn()
                .getResponse()
                .getHeader("Location");
        mockMvc.perform(get(location))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tripDays").value(2));
    }

    @Test
    void shortestAfricaTripAtAge30Costs300() throws Exception {
        LocalDate start = TODAY.plusDays(5);
        create("Brian Otieno", start.minusYears(30), start, start.plusDays(1), "AFRICA")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.travellerAge").value(30))
                .andExpect(jsonPath("$.premium").value(300.00));
    }

    @Test
    void loadingAppliesFromThe65thBirthdayOnStartDate() throws Exception {
        LocalDate start = TODAY.plusDays(5);
        LocalDate end = start.plusDays(9);
        create("Wanjiru Kamau", start.minusYears(65), start, end, "EUROPE")
                .andExpect(jsonPath("$.travellerAge").value(65))
                .andExpect(jsonPath("$.ageLoading").value(1.50))
                .andExpect(jsonPath("$.premium").value(5250.00));
        create("Wanjiru Kamau", start.plusDays(1).minusYears(65), start, end, "EUROPE")
                .andExpect(jsonPath("$.travellerAge").value(64))
                .andExpect(jsonPath("$.ageLoading").value(1.00))
                .andExpect(jsonPath("$.premium").value(3500.00));
    }

    @Test
    void longestWorldwideTripAtAge70() throws Exception {
        LocalDate start = TODAY.plusDays(5);
        create("Kipchoge Mutai", start.minusYears(70), start, start.plusDays(364), "WORLDWIDE")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tripDays").value(365))
                .andExpect(jsonPath("$.premium").value(328500.00));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void blankNameIsRejected(String name) throws Exception {
        expectFieldError(create(name, LocalDate.of(1990, 5, 1), TODAY, TODAY.plusDays(1), "AFRICA"), "travellerName");
    }

    @Test
    void nameLengthBoundary() throws Exception {
        create("a".repeat(100), LocalDate.of(1990, 5, 1), TODAY, TODAY.plusDays(1), "AFRICA")
                .andExpect(status().isCreated());
        expectFieldError(
                create("a".repeat(101), LocalDate.of(1990, 5, 1), TODAY, TODAY.plusDays(1), "AFRICA"), "travellerName");
    }

    @Test
    void dateOfBirthMustBeInThePast() throws Exception {
        expectFieldError(createValid(TODAY, TODAY, TODAY.plusDays(1)), "dateOfBirth");
        createValid(TODAY.minusDays(1), TODAY, TODAY.plusDays(1)).andExpect(status().isCreated());
    }

    @Test
    void ageOnStartDateBoundary() throws Exception {
        LocalDate start = TODAY.plusDays(5);
        createValid(start.minusYears(120), start, start.plusDays(1)).andExpect(status().isCreated());
        expectFieldError(createValid(start.minusYears(121), start, start.plusDays(1)), "dateOfBirth");
    }

    @Test
    void startDateBoundary() throws Exception {
        LocalDate dob = LocalDate.of(1990, 5, 1);
        expectFieldError(createValid(dob, TODAY.minusDays(1), TODAY.plusDays(1)), "startDate");
        createValid(dob, TODAY, TODAY.plusDays(1)).andExpect(status().isCreated());
    }

    @Test
    void todayIsTakenInNairobiNotUtc() throws Exception {
        // 22:00 UTC on 30 Nov is already 1 Dec in Nairobi.
        clock.set(Instant.parse("2026-11-30T22:00:00Z"));
        LocalDate dob = LocalDate.of(1990, 5, 1);
        expectFieldError(createValid(dob, TODAY, TODAY.plusDays(2)), "startDate");
        createValid(dob, TODAY.plusDays(1), TODAY.plusDays(2)).andExpect(status().isCreated());
    }

    @Test
    void endDateMustBeAfterStart() throws Exception {
        LocalDate dob = LocalDate.of(1990, 5, 1);
        LocalDate start = TODAY.plusDays(5);
        expectFieldError(createValid(dob, start, start.minusDays(1)), "endDate");
        expectFieldError(createValid(dob, start, start), "endDate");
        createValid(dob, start, start.plusDays(1))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tripDays").value(2));
    }

    @Test
    void tripLengthBoundary() throws Exception {
        LocalDate dob = LocalDate.of(1990, 5, 1);
        LocalDate start = TODAY.plusDays(5);
        createValid(dob, start, start.plusDays(364)).andExpect(status().isCreated());
        expectFieldError(createValid(dob, start, start.plusDays(365)), "endDate");
    }

    @Test
    void missingFieldsAreEachReported() throws Exception {
        ResultActions result = create("{}");
        for (String field : new String[] {"travellerName", "dateOfBirth", "startDate", "endDate", "region"}) {
            expectFieldError(result, field);
        }
    }

    @Test
    void unknownRegionIsMalformed() throws Exception {
        create("Brian Otieno", LocalDate.of(1990, 5, 1), TODAY, TODAY.plusDays(1), "ASIA")
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors").doesNotExist());
    }

    @Test
    void malformedJsonIsRejected() throws Exception {
        create("{not json").andExpect(status().isBadRequest());
    }

    // GET /api/quotes/{id}

    @Test
    void getReturnsQuote() throws Exception {
        long id = createdId();
        mockMvc.perform(get("/api/quotes/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.status").value("QUOTED"))
                .andExpect(jsonPath("$.createdAt").value("2026-11-30T09:00:00Z"))
                .andExpect(jsonPath("$.premium").value(1500.00));
    }

    @Test
    void getUnknownIdIs404() throws Exception {
        mockMvc.perform(get("/api/quotes/999999"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.requestId").exists());
    }

    @Test
    void nonNumericIdIs400() throws Exception {
        mockMvc.perform(get("/api/quotes/abc")).andExpect(status().isBadRequest());
    }

    @Test
    void getReportsExpiredAtTheSameInstantPurchaseFails() throws Exception {
        long id = createdId();
        clock.set(NOW.plus(Duration.ofDays(7)).minusSeconds(1));
        mockMvc.perform(get("/api/quotes/{id}", id))
                .andExpect(jsonPath("$.status").value("QUOTED"));
        clock.set(NOW.plus(Duration.ofDays(7)));
        mockMvc.perform(get("/api/quotes/{id}", id))
                .andExpect(jsonPath("$.status").value("EXPIRED"));
    }

    // POST /api/quotes/{id}/purchase

    @Test
    void purchaseSetsPolicyNumberAndDecidedAt() throws Exception {
        long id = createdId();
        clock.advance(Duration.ofHours(1));
        purchase(id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("BOUGHT"))
                .andExpect(jsonPath("$.decidedAt").value("2026-11-30T10:00:00Z"))
                .andExpect(jsonPath("$.policyNumber").value("TRV-2026-" + id));
        mockMvc.perform(get("/api/quotes/{id}", id))
                .andExpect(jsonPath("$.status").value("BOUGHT"))
                .andExpect(jsonPath("$.policyNumber").value("TRV-2026-" + id));
    }

    @Test
    void purchaseJustBeforeExpirySucceeds() throws Exception {
        long id = createdId();
        clock.set(NOW.plus(Duration.ofDays(6).plusHours(23).plusMinutes(59).plusSeconds(59)));
        purchase(id).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("BOUGHT"));
    }

    @Test
    void purchaseAtExactlySevenDaysIsExpired() throws Exception {
        long id = createdId();
        clock.set(NOW.plus(Duration.ofDays(7)));
        purchase(id)
                .andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value(containsString("expired on 2026-12-07T09:00:00Z")));
    }

    @Test
    void purchaseAfterEightDaysIsExpired() throws Exception {
        long id = createdId();
        clock.set(NOW.plus(Duration.ofDays(8)));
        purchase(id)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("expired")));
    }

    @Test
    void purchaseTwiceIsConflict() throws Exception {
        long id = createdId();
        purchase(id).andExpect(status().isOk());
        purchase(id)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("already bought")));
    }

    @Test
    void purchaseCancelledIsConflict() throws Exception {
        long id = createdId();
        cancel(id).andExpect(status().isOk());
        purchase(id)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("cancelled")));
    }

    @Test
    void purchaseUnknownIdIs404() throws Exception {
        purchase(999999).andExpect(status().isNotFound());
    }

    @Test
    void policyNumberYearComesFromNairobiTime() throws Exception {
        clock.set(Instant.parse("2026-12-31T20:00:00Z"));
        String body = createValid(LocalDate.of(1990, 5, 1), LocalDate.of(2027, 1, 5), LocalDate.of(2027, 1, 9))
                .andReturn()
                .getResponse()
                .getContentAsString();
        long id = ((Number) JsonPath.read(body, "$.id")).longValue();
        // 21:30 UTC on 31 Dec is 00:30 on 1 Jan in Nairobi.
        clock.set(Instant.parse("2026-12-31T21:30:00Z"));
        purchase(id).andExpect(jsonPath("$.policyNumber").value("TRV-2027-" + id));
    }

    // POST /api/quotes/{id}/cancel

    @Test
    void cancelQuotedQuote() throws Exception {
        long id = createdId();
        clock.advance(Duration.ofMinutes(5));
        cancel(id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.decidedAt").value("2026-11-30T09:05:00Z"))
                .andExpect(jsonPath("$.policyNumber").doesNotExist());
    }

    @Test
    void cancelExpiredQuoteIsAllowed() throws Exception {
        long id = createdId();
        clock.set(NOW.plus(Duration.ofDays(8)));
        cancel(id).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void cancelBoughtIsConflict() throws Exception {
        long id = createdId();
        purchase(id).andExpect(status().isOk());
        cancel(id)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("already bought")));
    }

    @Test
    void cancelTwiceIsConflict() throws Exception {
        long id = createdId();
        cancel(id).andExpect(status().isOk());
        cancel(id)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("already cancelled")));
    }

    @Test
    void cancelUnknownIdIs404() throws Exception {
        cancel(999999).andExpect(status().isNotFound());
    }

    // GET /api/policies

    @Test
    void policiesIsEmptyWhenNothingBought() throws Exception {
        createdId();
        mockMvc.perform(get("/api/policies")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void policiesListsOnlyBoughtNewestPurchaseFirst() throws Exception {
        long quoted = createdId();
        long cancelled = createdId();
        long boughtFirst = createdId();
        long boughtSecond = createdId();
        cancel(cancelled).andExpect(status().isOk());

        clock.advance(Duration.ofHours(1));
        purchase(boughtSecond).andExpect(status().isOk());
        clock.advance(Duration.ofHours(1));
        purchase(boughtFirst).andExpect(status().isOk());

        clock.set(NOW.plus(Duration.ofDays(7).plusHours(1)));
        mockMvc.perform(get("/api/quotes/{id}", quoted))
                .andExpect(jsonPath("$.status").value("EXPIRED"));

        mockMvc.perform(get("/api/policies"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id").value(boughtFirst))
                .andExpect(jsonPath("$[0].status").value("BOUGHT"))
                .andExpect(jsonPath("$[0].policyNumber").value("TRV-2026-" + boughtFirst))
                .andExpect(jsonPath("$[1].id").value(boughtSecond));
    }
}
