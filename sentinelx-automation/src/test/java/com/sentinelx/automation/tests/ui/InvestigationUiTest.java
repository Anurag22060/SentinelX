package com.sentinelx.automation.tests.ui;

import com.sentinelx.automation.base.BaseUiTest;
import com.sentinelx.automation.clients.*;
import com.sentinelx.automation.config.Config;
import com.sentinelx.automation.models.*;
import com.sentinelx.automation.pages.*;
import com.sentinelx.automation.utils.TestData;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import static org.assertj.core.api.Assertions.assertThat;

public class InvestigationUiTest extends BaseUiTest {

    private final AccountClient accounts = new AccountClient(Role.FRAUD_ANALYST);
    private final TransactionClient api = new TransactionClient(Role.FRAUD_ANALYST);

    @Test(groups = {"smoke", "regression", "critical"})
    public void investigatorTakesAnAlertToAClosedCase() {
        String alert = api.create(TransactionRequest.payment(accounts.newAccount(100_000), "15000"))
                .path("alertReference");
        loginAs(Role.INVESTIGATOR);

        InvestigationPage page = new AlertsPage(driver()).open().investigate(alert);
        page.assign("investigator");
        page.setPriority("CRITICAL");
        page.addNote("Verified identity with the account holder");
        page.moveTo("UNDER_INVESTIGATION", "Starting review");
        page.moveTo("CONFIRMED_FRAUD", "Holder denies the payment");
        page.moveTo("CLOSED", "Refunded");

        assertThat(page.timelineTypes())
                .containsExactly("CREATED", "ASSIGNED", "PRIORITY", "NOTE", "STATUS", "STATUS", "STATUS");
        assertThat(page.offers("UNDER_INVESTIGATION")).isFalse();
    }

    @Test(groups = {"regression", "negative"})
    public void analystIsNotOfferedADecision() {
        String alert = api.create(TransactionRequest.payment(accounts.newAccount(100_000), "15000"))
                .path("alertReference");
        String investigation = new InvestigationClient(Role.FRAUD_ANALYST).open(alert).path("reference");
        new InvestigationClient(Role.FRAUD_ANALYST).status(investigation, "UNDER_INVESTIGATION", "");
        loginAs(Role.FRAUD_ANALYST);

        InvestigationPage page = new InvestigationPage(driver()).open(investigation);
        assertThat(page.offers("CONFIRMED_FRAUD")).isFalse();
        assertThat(page.offers("FALSE_POSITIVE")).isFalse();
    }
}
