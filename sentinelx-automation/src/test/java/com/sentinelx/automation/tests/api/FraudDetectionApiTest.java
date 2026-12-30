package com.sentinelx.automation.tests.api;

import com.sentinelx.automation.api.Api;
import com.sentinelx.automation.base.BaseApiTest;
import com.sentinelx.automation.clients.*;
import com.sentinelx.automation.models.*;
import com.sentinelx.automation.utils.TestData;
import io.restassured.response.Response;
import java.math.BigDecimal;
import java.util.*;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import static com.sentinelx.automation.assertions.ApiAssertions.assertError;
import static com.sentinelx.automation.assertions.ApiAssertions.assertSchema;
import static org.assertj.core.api.Assertions.assertThat;

/** One scenario per detection rule, each on a fresh account so history is fully controlled. */
public class FraudDetectionApiTest extends BaseApiTest {

    private static List<String> rules(Response response) {
        return response.jsonPath().getList("ruleHits.ruleCode", String.class);
    }

    private Response pay(String account, String amount) {
        return transactions.create(TransactionRequest.payment(account, amount));
    }

    @Test(groups = {"regression"})
    public void allEightRulesAreConfigured() {
        Response response = Api.as(Role.AUDITOR).get("/api/fraud/rules");
        assertThat(response.jsonPath().getList("code", String.class)).containsExactlyInAnyOrder("HIGH_AMOUNT",
                "VELOCITY_WINDOW", "RAPID_FIRE", "UNUSUAL_LOCATION", "REPEATED_FAILURES", "UNUSUAL_ACTIVITY",
                "SUSPICIOUS_DEVICE", "LIMIT_BREACH");
    }

    @Test(groups = {"regression", "critical"})
    public void rapidAndVelocityRulesFireOnABurst() {
        String account = newAccount();
        assertThat(rules(pay(account, "5.00"))).isEmpty();
        assertThat(rules(pay(account, "5.00"))).isEmpty();
        assertThat(rules(pay(account, "5.00"))).containsExactly("RAPID_FIRE");
        pay(account, "5.00");
        Response fifth = pay(account, "5.00");
        assertThat(rules(fifth)).containsExactly("RAPID_FIRE", "VELOCITY_WINDOW");
        assertThat(fifth.jsonPath().getString("status")).isEqualTo("FLAGGED");
    }

    @Test(groups = {"regression"})
    public void unfamiliarCountryIsExplained() {
        Response response = transactions.create(TransactionRequest.payment(newAccount(), "10").withCountry("BR"));
        assertThat(rules(response)).containsExactly("UNUSUAL_LOCATION");
        assertThat(response.jsonPath().getString("ruleHits[0].explanation")).contains("BR").contains("US");
    }

    @Test(groups = {"regression", "critical"})
    public void listedDeviceRaisesTheScoreUntilItIsRemoved() {
        String device = TestData.unique("bad-device");
        Api.as(Role.FRAUD_ANALYST).body(Map.of("deviceId", device, "reason", "automation"))
                .post("/api/fraud/devices").then().statusCode(201);
        try {
            Response hit = transactions.create(TransactionRequest.payment(newAccount(), "10").withDevice(device));
            assertThat(rules(hit)).containsExactly("SUSPICIOUS_DEVICE");
            assertThat(hit.jsonPath().getInt("riskScore")).isEqualTo(40);
        } finally {
            Api.as(Role.FRAUD_ANALYST).delete("/api/fraud/devices/{d}", device).then().statusCode(204);
        }
        assertThat(rules(transactions.create(TransactionRequest.payment(newAccount(), "10").withDevice(device))))
                .isEmpty();
    }

    @Test(groups = {"regression"})
    public void repeatedFailedAttemptsAreDetected() {
        String account = accounts.newAccount(100);
        for (int i = 0; i < 3; i++) assertError(pay(account, "500"), 422, "INSUFFICIENT_FUNDS");
        assertThat(rules(pay(account, "1"))).contains("REPEATED_FAILURES");
    }

    @Test(groups = {"regression"})
    public void spendingFarAboveTheAverageIsUnusual() {
        String account = newAccount();
        for (int i = 0; i < 3; i++) pay(account, "10.00");
        assertThat(rules(pay(account, "200.00"))).contains("UNUSUAL_ACTIVITY");
    }

    @Test(groups = {"regression"})
    public void rollingDailyLimitBreachIsDetected() {
        String account = accounts.create(new AccountRequest("Daily", "USD", new BigDecimal("5000"),
                new BigDecimal("600"), new BigDecimal("1000"), "US")).path("accountNumber");
        assertThat(rules(pay(account, "600"))).isEmpty();
        assertThat(rules(pay(account, "400.01"))).containsExactly("LIMIT_BREACH");
    }
}
