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

public class TransactionUiTest extends BaseUiTest {

    private final AccountClient accounts = new AccountClient(Role.FRAUD_ANALYST);
    private final TransactionClient api = new TransactionClient(Role.FRAUD_ANALYST);

    private TransactionsPage openAs(Role role) {
        loginAs(role);
        return new TransactionsPage(driver()).open();
    }

    @Test(groups = {"smoke", "regression"})
    public void analystSubmitsARoutinePayment() {
        String account = accounts.newAccount(5000);
        TransactionsPage page = openAs(Role.FRAUD_ANALYST);
        page.create(TransactionRequest.payment(account, "120.00"));
        assertThat(page.detailStatus()).isEqualTo("APPROVED");
        assertThat(page.detailRiskScore()).isZero();
    }

    @Test(groups = {"regression", "critical"})
    public void flaggedPaymentIsExplainedAndCanBeApproved() {
        String account = accounts.newAccount(100_000);
        TransactionsPage page = openAs(Role.FRAUD_ANALYST);
        page.create(TransactionRequest.payment(account, "15000"));
        assertThat(page.detailStatus()).isEqualTo("FLAGGED");
        assertThat(page.firedRules()).containsExactly("HIGH_AMOUNT");

        page.approve();
        page.awaitDetailStatus("APPROVED");
        toast().await("success", "approved");
    }

    @Test(groups = {"regression", "negative"})
    public void serverRefusalIsShownOnTheForm() {
        String account = accounts.newAccount(10);
        TransactionsPage page = openAs(Role.FRAUD_ANALYST);
        page.create(TransactionRequest.payment(account, "11"));
        assertThat(page.formError()).contains("was refused");
    }

    @Test(groups = {"regression"})
    public void searchAndStatusFilterNarrowTheTable() {
        String account = accounts.newAccount(100_000);
        String approved = api.create(TransactionRequest.payment(account, "5")).path("reference");
        String flagged = api.create(TransactionRequest.payment(account, "12000")).path("reference");

        TransactionsPage page = openAs(Role.AUDITOR);
        page.search(account);
        page.table.awaitRowCount(2);
        page.filterStatus("FLAGGED");
        assertThat(page.table.awaitRowCount(1).getFirst().getAttribute("data-ref")).isEqualTo(flagged)
                .isNotEqualTo(approved);
    }

    @Test(groups = {"regression", "negative"})
    public void auditorCannotCreateOrDecide() {
        String reference = api.create(TransactionRequest.payment(accounts.newAccount(100_000), "15000"))
                .path("reference");
        TransactionsPage page = openAs(Role.AUDITOR);
        assertThat(page.canCreate()).isFalse();
        page.search(reference);
        page.table.awaitRowCount(1);
        page.table.open(reference);
        assertThat(page.decisionButtonsShown()).isFalse();
    }
}
