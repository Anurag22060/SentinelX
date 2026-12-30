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

import java.time.LocalDate;
import java.time.ZoneOffset;

public class AnalyticsApiTest extends BaseApiTest {

    @Test(groups = {"smoke", "regression"})
    public void summaryReflectsNewActivity() {
        flaggedPayment(newAccount()).then().statusCode(201);
        Response response = Api.as(Role.AUDITOR).get("/api/analytics/summary");
        assertSchema(response, "summary.json");
        assertThat(response.jsonPath().getInt("totalTransactions")).isPositive();
        assertThat(response.jsonPath().getInt("suspiciousTransactions")).isPositive();
        assertThat(response.jsonPath().getInt("openAlerts")).isPositive();
    }

    @Test(groups = {"regression"})
    public void trendsReturnOnePointPerDayInTheRange() {
        LocalDate to = LocalDate.now(ZoneOffset.UTC);
        Response response = Api.as(Role.ADMIN).queryParam("from", to.minusDays(6).toString())
                .queryParam("to", to.toString()).get("/api/analytics/trends");
        assertThat(response.jsonPath().getList("date", String.class)).hasSize(7).endsWith(to.toString());
    }

    @Test(groups = {"regression", "negative"})
    public void invalidRangesAreRejected() {
        assertError(Api.as(Role.ADMIN).get("/api/analytics/summary?from=2026-02-01&to=2026-01-01"), 422,
                "INVALID_DATE_RANGE");
        assertError(Api.as(Role.ADMIN).get("/api/analytics/summary?from=yesterday"), 400, "MALFORMED_REQUEST");
    }

    @Test(groups = {"regression"})
    public void riskDistributionAndSecurityEventsAreAvailable() {
        flaggedPayment(newAccount());
        Api.as(Role.ADMIN).get("/api/analytics/risk-distribution").then().statusCode(200)
                .body("levels.keySet()", org.hamcrest.Matchers.hasItems("LOW", "MEDIUM", "HIGH", "CRITICAL"));
        assertThat(Api.as(Role.ADMIN).get("/api/analytics/security-events").jsonPath().getList("action"))
                .isNotEmpty();
    }
}
