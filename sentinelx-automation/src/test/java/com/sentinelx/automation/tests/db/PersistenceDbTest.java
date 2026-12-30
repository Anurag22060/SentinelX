package com.sentinelx.automation.tests.db;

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

import com.sentinelx.automation.database.Db;
import com.sentinelx.automation.database.Queries;

/** Verifies with SQL what the API claims to have stored. */
public class PersistenceDbTest extends BaseApiTest {

    @Test(groups = {"smoke", "regression"})
    public void transactionAndRiskScoreArePersisted() {
        String account = newAccount();
        Response response = flaggedPayment(account);
        String reference = response.path("reference");

        Map<String, Object> row = Queries.transaction(reference);
        assertThat(row).containsEntry("account_number", account).containsEntry("status", "FLAGGED")
                .containsEntry("risk_score", 60).containsEntry("created_by", "analyst");
        assertThat((BigDecimal) row.get("amount")).isEqualByComparingTo("15000");
        assertThat(Queries.ruleHits(reference)).singleElement()
                .satisfies(hit -> assertThat(hit).containsEntry("rule_code", "HIGH_AMOUNT").containsEntry("score", 60));
        assertThat((BigDecimal) Queries.account(account).get("held_amount")).isEqualByComparingTo("15000");
    }

    @Test(groups = {"regression", "critical"})
    public void exactlyOneAlertIsGeneratedForASuspiciousTransaction() {
        Response flagged = flaggedPayment(newAccount());
        Response clean = transactions.create(TransactionRequest.payment(newAccount(), "10"));
        assertThat(Queries.alertsFor(flagged.path("reference"))).singleElement()
                .satisfies(a -> assertThat(a).containsEntry("status", "OPEN")
                        .containsEntry("reference", flagged.path("alertReference")));
        assertThat(Queries.alertsFor(clean.path("reference"))).isEmpty();
    }

    @Test(groups = {"regression"})
    public void accountStatusChangesArePersistedAndAudited() {
        String account = newAccount();
        accounts.freeze(account, "database check");
        assertThat(Queries.account(account)).containsEntry("status", "FROZEN")
                .containsEntry("status_reason", "database check");
        accounts.unfreeze(account, "done");
        assertThat(Queries.account(account)).containsEntry("status", "ACTIVE").containsEntry("status_reason", null);
        assertThat(Queries.auditActions(account))
                .containsExactly("ACCOUNT_CREATED", "ACCOUNT_FROZEN", "ACCOUNT_UNFROZEN");
    }

    @Test(groups = {"regression"})
    public void investigationHistoryIsStoredInOrder() {
        String reference = cases.open(flaggedPayment(newAccount()).path("alertReference")).path("reference");
        cases.note(reference, "first note");
        cases.status(reference, "UNDER_INVESTIGATION", "starting");
        assertThat(Queries.investigationHistory(reference)).extracting(r -> r.get("type"))
                .containsExactly("CREATED", "NOTE", "STATUS");
        assertThat(Queries.investigationHistory(reference)).extracting(r -> r.get("actor"))
                .containsOnly("investigator");
    }

    @Test(groups = {"regression", "critical", "negative"})
    public void failingBatchRollsBackEveryItem() {
        String account = accounts.newAccount(1000);
        long auditBefore = Db.count("select count(*) from audit_logs where entity_id = ?", account);

        assertError(transactions.batch(List.of(TransactionRequest.payment(account, "100"),
                TransactionRequest.payment(account, "5000"))), 422, "BATCH_REJECTED");

        assertThat(Queries.transactionCount(account)).isZero();
        assertThat((BigDecimal) Queries.account(account).get("balance")).isEqualByComparingTo("1000");
        assertThat(Db.count("select count(*) from audit_logs where entity_id = ?", account)).isEqualTo(auditBefore);
    }

    @Test(groups = {"regression", "negative"})
    public void refusedAttemptIsStoredWithItsReasonButMovesNoMoney() {
        String account = accounts.newAccount(50);
        assertError(transactions.create(TransactionRequest.payment(account, "60")), 422, "INSUFFICIENT_FUNDS");
        assertThat(Db.one("select t.status, t.failure_reason from transactions t join accounts a on a.id = t.account_id "
                + "where a.account_number = ?", account))
                .containsEntry("status", "FAILED").containsEntry("failure_reason", "INSUFFICIENT_FUNDS");
        assertThat((BigDecimal) Queries.account(account).get("balance")).isEqualByComparingTo("50");
    }

    @Test(groups = {"regression", "critical"})
    public void ledgerIsConsistentAcrossApprovalsRejectionsAndDeposits() {
        String account = newAccount();
        // The flagged payment goes first: a third attempt within a minute would add the rapid-fire score.
        transactions.reject(flaggedPayment(account).path("reference")).then().statusCode(200);
        transactions.create(TransactionRequest.payment(account, "100.50")).then().statusCode(201);
        transactions.create(TransactionRequest.payment(account, "500").withType("DEPOSIT")).then().statusCode(201);

        Map<String, Object> ledger = Db.one("""
                select 200000 + coalesce(sum(case when t.type in ('DEPOSIT','REFUND') then t.amount else -t.amount end), 0)
                       as expected, max(a.balance) as balance, max(a.held_amount) as held
                from transactions t join accounts a on a.id = t.account_id
                where a.account_number = ? and t.status = 'APPROVED'""", account);
        assertThat((BigDecimal) ledger.get("balance")).isEqualByComparingTo((BigDecimal) ledger.get("expected"));
        assertThat((BigDecimal) ledger.get("held")).isEqualByComparingTo("0");
    }

    @Test(groups = {"regression", "negative"})
    public void auditTrailCannotBeRewritten() {
        newAccount();
        assertThat(Db.rejectionOf("update audit_logs set actor = 'x' where id = (select max(id) from audit_logs)"))
                .contains("append-only");
        assertThat(Db.rejectionOf("delete from audit_logs where id = (select max(id) from audit_logs)"))
                .contains("append-only");
    }
}
