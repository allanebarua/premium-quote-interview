package ke.apa.api.quote;

import java.math.BigDecimal;

/** Travel region and its current daily rate in KES. Quotes copy the rate, so changing it here never reprices old quotes. */
public enum Region {
    AFRICA(new BigDecimal("150.00")),
    EUROPE(new BigDecimal("350.00")),
    WORLDWIDE(new BigDecimal("600.00"));

    private final BigDecimal dailyRate;

    Region(BigDecimal dailyRate) {
        this.dailyRate = dailyRate;
    }

    public BigDecimal dailyRate() {
        return dailyRate;
    }
}
