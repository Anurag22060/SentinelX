package com.sentinelx.automation.models;

import java.math.BigDecimal;

public record AccountRequest(String holderName, String currency, BigDecimal openingBalance,
                             BigDecimal singleTxnLimit, BigDecimal dailyLimit, String homeCountry) {

    public static AccountRequest funded(String holder, long balance) {
        return new AccountRequest(holder, "USD", BigDecimal.valueOf(balance), null, null, "US");
    }
}
