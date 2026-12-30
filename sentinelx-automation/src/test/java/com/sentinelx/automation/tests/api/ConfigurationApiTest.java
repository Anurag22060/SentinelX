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

/**
 * Mutates global detection settings, so it belongs only to the "configuration" group, which the suites
 * run sequentially after everything else. Every change is restored.
 */
@Test(groups = {"configuration"})
public class ConfigurationApiTest extends BaseApiTest {

    private Response putRule(Role role, Map<String, Object> rule) {
        return Api.as(role).body(rule).put("/api/fraud/rules/{code}", "HIGH_AMOUNT");
    }

    private static Map<String, Object> highAmount(int threshold) {
        return Map.of("enabled", true, "weight", 60, "threshold", threshold);
    }

    @Test
    public void thresholdChangeAppliesToTheNextTransaction() {
        try {
            putRule(Role.ADMIN, highAmount(500)).then().statusCode(200);
            Response response = transactions.create(TransactionRequest.payment(newAccount(), "600"));
            assertThat(response.jsonPath().getString("status")).isEqualTo("FLAGGED");
        } finally {
            putRule(Role.ADMIN, highAmount(10000)).then().statusCode(200);
        }
    }

    @Test
    public void onlyAdminsChangeRules() {
        assertError(putRule(Role.FRAUD_ANALYST, highAmount(1)), 403, "ACCESS_DENIED");
    }

    @Test
    public void inconsistentDecisionThresholdsAreRejected() {
        assertError(Api.as(Role.ADMIN).body(Map.of("flagThreshold", 80, "blockThreshold", 80))
                .put("/api/fraud/settings"), 422, "INVALID_THRESHOLDS");
    }
}
