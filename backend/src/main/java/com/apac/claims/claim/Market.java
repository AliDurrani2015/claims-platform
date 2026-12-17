package com.apac.claims.claim;

import java.math.BigDecimal;

/**
 * The six markets. The brief does not name them, so these are an assumption.
 * Officer authority is the most an officer may approve alone, in local currency.
 */
public enum Market {
    SG("SGD", "10000"),
    MY("MYR", "30000"),
    TH("THB", "250000"),
    ID("IDR", "100000000"),
    VN("VND", "200000000"),
    PH("PHP", "400000");

    private final String currency;
    private final BigDecimal officerAuthority;

    Market(String currency, String officerAuthority) {
        this.currency = currency;
        this.officerAuthority = new BigDecimal(officerAuthority);
    }

    public String currency() { return currency; }

    public BigDecimal officerAuthority() { return officerAuthority; }
}
