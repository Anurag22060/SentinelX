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

public class InvestigationApiTest extends BaseApiTest {

    private String openCase() {
        String alert = flaggedPayment(newAccount()).path("alertReference");
        Response response = cases.open(alert);
        assertThat(response.statusCode()).isEqualTo(201);
        assertSchema(response, "investigation.json");
        return response.path("reference");
    }

    @Test(groups = {"smoke", "regression"})
    public void alertIsRaisedAndCanBeInvestigatedOnce() {
        String alert = flaggedPayment(newAccount()).path("alertReference");
        assertThat(cases.alert(alert).jsonPath().getString("status")).isEqualTo("OPEN");
        assertThat(cases.open(alert).jsonPath().getString("priority")).isEqualTo("HIGH");
        assertThat(cases.alert(alert).jsonPath().getString("status")).isEqualTo("INVESTIGATING");
        assertError(cases.open(alert), 409, "INVESTIGATION_EXISTS");
    }

    @Test(groups = {"regression", "negative"})
    public void workflowRejectsSkippedStepsAndUncommentedDecisions() {
        String reference = openCase();
        assertError(cases.status(reference, "CONFIRMED_FRAUD", "skip"), 409, "INVALID_STATUS_TRANSITION");
        assertError(cases.status(reference, "CLOSED", "skip"), 409, "INVALID_STATUS_TRANSITION");
        cases.status(reference, "UNDER_INVESTIGATION", "").then().statusCode(200);
        assertError(cases.status(reference, "FALSE_POSITIVE", " "), 422, "COMMENT_REQUIRED");
    }

    @Test(groups = {"regression", "negative"})
    public void closedCasesAreImmutable() {
        String reference = openCase();
        cases.status(reference, "UNDER_INVESTIGATION", "");
        cases.status(reference, "FALSE_POSITIVE", "verified with customer");
        cases.status(reference, "CLOSED", "done").then().statusCode(200);
        assertError(cases.note(reference, "late note"), 409, "INVESTIGATION_CLOSED");
        assertError(cases.priority(reference, "LOW"), 409, "INVESTIGATION_CLOSED");
    }

    @Test(groups = {"regression", "negative"})
    public void rolesConstrainAssignmentAndDecisions() {
        String reference = openCase();
        InvestigationClient analyst = new InvestigationClient(Role.FRAUD_ANALYST);
        assertError(cases.assign(reference, "admin"), 403, "ACCESS_DENIED");
        assertError(analyst.assign(reference, "auditor"), 422, "INVALID_ASSIGNEE");
        analyst.assign(reference, "investigator").then().statusCode(200);
        analyst.status(reference, "UNDER_INVESTIGATION", "").then().statusCode(200);
        assertError(analyst.status(reference, "CONFIRMED_FRAUD", "x"), 403, "ACCESS_DENIED");
    }

    @Test(groups = {"regression"})
    public void directApprovalIsBlockedWhileUnderInvestigation() {
        Response payment = flaggedPayment(newAccount());
        cases.open(payment.path("alertReference")).then().statusCode(201);
        assertError(transactions.approve(payment.path("reference")), 409, "INVESTIGATION_IN_PROGRESS");
    }
}
