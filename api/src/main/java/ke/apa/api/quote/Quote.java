package ke.apa.api.quote;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * A priced travel quote. Inputs, the region rate and the premium are stored; trip days, age,
 * loading, expiry and the {@code EXPIRED} status are derived on read so they can't drift.
 */
@Entity
@Table(name = "quotes")
public class Quote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String travellerName;

    @Column(nullable = false)
    private LocalDate dateOfBirth;

    @Column(nullable = false)
    private LocalDate startDate;

    @Column(nullable = false)
    private LocalDate endDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Region region;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal regionRate;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal premium;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private QuoteStatus status;

    @Column(nullable = false)
    private Instant createdAt;

    private Instant decidedAt;

    @Column(unique = true, length = 32)
    private String policyNumber;

    protected Quote() {}

    public Quote(
            String travellerName,
            LocalDate dateOfBirth,
            LocalDate startDate,
            LocalDate endDate,
            Region region,
            BigDecimal regionRate,
            BigDecimal premium,
            Instant createdAt) {
        this.travellerName = travellerName;
        this.dateOfBirth = dateOfBirth;
        this.startDate = startDate;
        this.endDate = endDate;
        this.region = region;
        this.regionRate = regionRate;
        this.premium = premium;
        this.status = QuoteStatus.QUOTED;
        this.createdAt = createdAt;
    }

    public Instant expiresAt() {
        return createdAt.plus(QuoteRules.VALIDITY);
    }

    /** Stored status, except a {@code QUOTED} quote reads as {@code EXPIRED} from {@code expiresAt} on. */
    public QuoteStatus statusAt(Instant now) {
        if (status == QuoteStatus.QUOTED && !now.isBefore(expiresAt())) {
            return QuoteStatus.EXPIRED;
        }
        return status;
    }

    /** Requires a persisted quote, because the policy number embeds the id. */
    public void purchase(Instant now) {
        QuoteStatus current = statusAt(now);
        if (!current.canMoveTo(QuoteStatus.BOUGHT)) {
            throw QuoteStatusConflictException.cannotPurchase(this, current);
        }
        this.status = QuoteStatus.BOUGHT;
        this.decidedAt = now;
        this.policyNumber = policyNumberFor(id, now);
    }

    public void cancel(Instant now) {
        QuoteStatus current = statusAt(now);
        if (!current.canMoveTo(QuoteStatus.CANCELLED)) {
            throw QuoteStatusConflictException.cannotCancel(this, current);
        }
        this.status = QuoteStatus.CANCELLED;
        this.decidedAt = now;
    }

    static String policyNumberFor(long id, Instant purchasedAt) {
        return "TRV-" + purchasedAt.atZone(QuoteRules.ZONE).getYear() + "-" + id;
    }

    public Long getId() {
        return id;
    }

    public String getTravellerName() {
        return travellerName;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public Region getRegion() {
        return region;
    }

    public BigDecimal getRegionRate() {
        return regionRate;
    }

    public BigDecimal getPremium() {
        return premium;
    }

    public QuoteStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getDecidedAt() {
        return decidedAt;
    }

    public String getPolicyNumber() {
        return policyNumber;
    }
}
