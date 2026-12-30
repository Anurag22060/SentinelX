package com.sentinelx.automation.tests.e2e;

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

import com.sentinelx.automation.database.Queries;
import java.util.concurrent.*;
import java.util.stream.IntStream;

/** The end-to-end business scenarios, verified through the API and the database. */
public class FraudLifecycleE2ETest extends BaseApiTest {

    @Test(groups = {"smoke", "regression", "critical"})
    public void detectAlertInvestigateAndConfirmFraud() {
        String account = newAccount();
        Response payment = flaggedPayment(account);
        assertThat(payment.jsonPath().getList("ruleHits.ruleCode")).contains("HIGH_AMOUNT");

        String investigation = cases.open(payment.path("alertReference")).path("reference");
        cases.assign(investigation, "investigator").then().statusCode(200);
        cases.status(investigation, "UNDER_INVESTIGATION", "Contacting customer").then().statusCode(200);
        cases.note(investigation, "Customer does not recognise the payment").then().statusCode(201);
        cases.status(investigation, "CONFIRMED_FRAUD", "Card compromised").then().statusCode(200);
        cases.status(investigation, "CLOSED", "Funds protected").then().statusCode(200);

        assertThat(transactions.get(payment.path("reference")).jsonPath().getString("status")).isEqualTo("REJECTED");
        assertThat(Queries.account(account)).containsEntry("status", "FROZEN");
        assertThat((BigDecimal) Queries.account(account).get("balance")).isEqualByComparingTo("200000");
        assertThat(Queries.alertsFor(payment.path("reference")).getFirst()).containsEntry("status", "CONFIRMED_FRAUD");
    }

    @Test(groups = {"regression", "critical"})
    public void rapidTransactionsAreDetectedAsSuspicious() {
        String account = newAccount();
        List<String> statuses = IntStream.range(0, 6)
                .mapToObj(i -> transactions.create(TransactionRequest.payment(account, "20")))
                .map(r -> r.jsonPath().getString("status"))
                .toList();
        assertThat(statuses).startsWith("APPROVED", "APPROVED").endsWith("FLAGGED", "FLAGGED");
    }

    @Test(groups = {"smoke", "regression", "critical", "negative"})
    public void frozenAccountRefusesNewTransactions() {
        String account = newAccount();
        accounts.freeze(account, "Suspected takeover").then().statusCode(200);
        assertError(transactions.create(TransactionRequest.payment(account, "10")), 422, "ACCOUNT_FROZEN");
        assertThat((BigDecimal) Queries.account(account).get("balance")).isEqualByComparingTo("200000");
    }

    @Test(groups = {"regression", "critical", "negative"})
    public void highRiskTransactionCannotBeApprovedWithoutPermission() {
        String reference = flaggedPayment(newAccount()).path("reference");
        for (Role role : List.of(Role.AUDITOR, Role.INVESTIGATOR)) {
            assertError(new TransactionClient(role).approve(reference), 403, "ACCESS_DENIED");
        }
        assertThat(Queries.transaction(reference)).containsEntry("status", "FLAGGED").containsEntry("decided_by", null);
    }

    @Test(groups = {"regression", "critical"})
    public void falsePositiveReleasesTheTransactionAndKeepsHistory() {
        String account = newAccount();
        Response payment = flaggedPayment(account);
        String investigation = cases.open(payment.path("alertReference")).path("reference");
        cases.status(investigation, "UNDER_INVESTIGATION", "");
        cases.status(investigation, "FALSE_POSITIVE", "Customer confirmed purchase").then().statusCode(200);

        assertThat(Queries.transaction(payment.path("reference"))).containsEntry("status", "APPROVED");
        assertThat((BigDecimal) Queries.account(account).get("balance")).isEqualByComparingTo("185000");
        assertThat(Queries.account(account)).containsEntry("status", "ACTIVE").containsEntry("risk_score", 0);
        assertThat(cases.get(investigation).jsonPath().getList("history.detail", String.class))
                .anyMatch(d -> d.contains("UNDER_INVESTIGATION -> FALSE_POSITIVE"));
    }

    @Test(groups = {"regression", "critical"})
    public void simultaneousDuplicateSubmissionsCreateOneTransaction() {
        String account = newAccount();
        TransactionRequest request = TransactionRequest.payment(account, "75");
        String key = TestData.unique("dup");

        List<Response> responses = concurrently(6, () -> transactions.create(request, key));

        assertThat(responses).extracting(Response::statusCode).containsOnly(200, 201)
                .filteredOn(code -> code == 201).hasSize(1);
        assertThat(responses).extracting(r -> r.jsonPath().getString("reference")).containsOnly(
                responses.getFirst().jsonPath().getString("reference"));
        assertThat(Queries.transactionCount(account)).isEqualTo(1);
    }

    @Test(groups = {"regression", "critical"})
    public void concurrentSpendingNeverOverdrawsTheAccount() {
        String account = accounts.newAccount(1000);

        List<Response> responses = concurrently(10,
                () -> transactions.create(TransactionRequest.payment(account, "200")));

        assertThat(responses).filteredOn(r -> r.statusCode() == 201).hasSize(5);
        assertThat(responses).filteredOn(r -> r.statusCode() == 422).hasSize(5)
                .extracting(r -> r.jsonPath().getString("code")).containsOnly("INSUFFICIENT_FUNDS");
        Map<String, Object> row = Queries.account(account);
        BigDecimal balance = (BigDecimal) row.get("balance");
        BigDecimal held = (BigDecimal) row.get("held_amount");
        // Every cent is either spent or held for review.
        assertThat(balance.subtract(held)).isEqualByComparingTo("0");
    }

    @Test(groups = {"regression", "critical"})
    public void everySensitiveOperationLeavesAnAuditRecord() {
        String account = newAccount();
        Response first = flaggedPayment(account);
        transactions.approve(first.path("reference"));
        accounts.freeze(account, "audit check");
        accounts.unfreeze(account, "audit check");
        Response second = flaggedPayment(account);
        String investigation = cases.open(second.path("alertReference")).path("reference");
        cases.note(investigation, "noted");

        assertThat(Queries.auditActions(first.path("reference")))
                .containsExactly("TRANSACTION_CREATED", "TRANSACTION_APPROVED");
        assertThat(Queries.auditActions(first.path("alertReference"))).containsExactly("ALERT_RAISED");
        assertThat(Queries.auditActions(account))
                .containsExactly("ACCOUNT_CREATED", "ACCOUNT_FROZEN", "ACCOUNT_UNFROZEN");
        assertThat(Queries.auditActions(investigation))
                .containsExactly("INVESTIGATION_CREATED", "INVESTIGATION_NOTE");
    }

    /** Releases all requests at the same instant to maximise contention. */
    private static List<Response> concurrently(int count, Callable<Response> call) {
        CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService pool = Executors.newFixedThreadPool(count)) {
            List<Future<Response>> futures = IntStream.range(0, count)
                    .mapToObj(i -> pool.submit(() -> {
                        start.await();
                        return call.call();
                    })).toList();
            start.countDown();
            List<Response> out = new ArrayList<>();
            for (Future<Response> future : futures) out.add(future.get(60, TimeUnit.SECONDS));
            return out;
        } catch (Exception e) {
            throw new IllegalStateException("Concurrent execution failed", e);
        }
    }
}
