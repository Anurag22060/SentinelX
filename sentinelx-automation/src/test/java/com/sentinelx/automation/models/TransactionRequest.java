package com.sentinelx.automation.models;

import com.sentinelx.automation.utils.TestData;
import java.math.BigDecimal;

public record TransactionRequest(String accountNumber, BigDecimal amount, String currency, String type,
                                 String merchant, String country, String city, String deviceId, String deviceInfo) {

    /** A routine, low-risk domestic payment from a fresh device. */
    public static TransactionRequest payment(String account, String amount) {
        return new TransactionRequest(account, new BigDecimal(amount), "USD", "PAYMENT", "Test Merchant", "US",
                "Boston", TestData.unique("dev"), "Automation");
    }

    public TransactionRequest withCountry(String value) {
        return new TransactionRequest(accountNumber, amount, currency, type, merchant, value, city, deviceId, deviceInfo);
    }

    public TransactionRequest withDevice(String value) {
        return new TransactionRequest(accountNumber, amount, currency, type, merchant, country, city, value, deviceInfo);
    }

    public TransactionRequest withType(String value) {
        return new TransactionRequest(accountNumber, amount, currency, value, merchant, country, city, deviceId, deviceInfo);
    }
}
