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

public class TransactionApiTest extends BaseApiTest {

    @Test(groups = {"smoke", "regression"})
    public void routinePaymentIsApprovedAndDebited() {
        String account = newAccount();
        Response response = transactions.create(TransactionRequest.payment(account, "250.75"));
        assertThat(response.statusCode()).isEqualTo(201);
        assertSchema(response, "transaction.json");
        assertThat(response.header("Location")).endsWith(response.jsonPath().getString("reference"));
        assertThat(response.jsonPath().getString("status")).isEqualTo("APPROVED");
        assertThat(new BigDecimal(accounts.get(account).jsonPath().getString("balance")))
                .isEqualByComparingTo("199749.25");
    }

    @DataProvider
    public Object[][] invalidTransactions() {
        return TestData.provider("invalid-transactions.json");
    }

    @SuppressWarnings("unchecked")
    @Test(dataProvider = "invalidTransactions", groups = {"regression", "negative"})
    public void invalidPayloadsAreRejected(Map<String, Object> row) {
        Map<String, Object> body = new HashMap<>(Map.of("accountNumber", "SX0000000000", "amount", 10,
                "currency", "USD", "type", "PAYMENT", "merchant", "M", "country", "US", "deviceId", "d-1"));
        body.putAll((Map<String, Object>) row.get("override"));
        Response response = transactions.create(body);
        assertError(response, 400, (String) row.get("code"));
        if (row.get("field") != null) {
            assertThat(response.jsonPath().getList("fieldErrors.field", String.class)).contains((String) row.get("field"));
        }
    }

    @Test(groups = {"regression", "negative"})
    public void malformedJsonIsRejected() {
        assertError(Api.as(Role.ADMIN).body("{\"amount\": ").post("/api/transactions"), 400, "MALFORMED_REQUEST");
    }

    @Test(groups = {"regression", "negative"})
    public void businessRulesRejectUnknownAccountWrongCurrencyAndOverdraft() {
        assertError(transactions.create(TransactionRequest.payment("SX0000000000", "5")), 404, "NOT_FOUND");

        String poor = accounts.newAccount(100);
        TransactionRequest euro = new TransactionRequest(poor, BigDecimal.ONE, "EUR", "PAYMENT", "M", "US", null,
                "d", null);
        assertError(transactions.create(euro), 422, "CURRENCY_MISMATCH");
        assertError(transactions.create(TransactionRequest.payment(poor, "100.01")), 422, "INSUFFICIENT_FUNDS");
        transactions.create(TransactionRequest.payment(poor, "100.00")).then().statusCode(201);
    }

    @DataProvider
    public Object[][] amountBoundaries() {
        return new Object[][]{{"0.01", "APPROVED", 0}, {"9999.99", "APPROVED", 0}, {"10000.00", "FLAGGED", 60},
                {"50000.00", "FLAGGED", 60}, {"50000.01", "BLOCKED", 90}};
    }

    @Test(dataProvider = "amountBoundaries", groups = {"regression", "critical"})
    public void riskDecisionFollowsAmountBoundaries(String amount, String status, int score) {
        Response response = transactions.create(TransactionRequest.payment(newAccount(), amount));
        assertThat(response.statusCode()).isEqualTo(201);
        assertThat(response.jsonPath().getString("status")).isEqualTo(status);
        assertThat(response.jsonPath().getInt("riskScore")).isEqualTo(score);
    }

    @Test(groups = {"regression"})
    public void approvingAFlaggedPaymentReleasesTheHoldAndDebits() {
        String account = newAccount();
        String reference = flaggedPayment(account).path("reference");
        assertThat(new BigDecimal(accounts.get(account).jsonPath().getString("availableBalance")))
                .isEqualByComparingTo("185000");

        transactions.approve(reference).then().statusCode(200);
        Response after = accounts.get(account);
        assertThat(new BigDecimal(after.jsonPath().getString("balance"))).isEqualByComparingTo("185000");
        assertThat(new BigDecimal(after.jsonPath().getString("heldAmount"))).isEqualByComparingTo("0");
        assertError(transactions.approve(reference), 409, "INVALID_TRANSACTION_STATE");
    }

    @Test(groups = {"regression"})
    public void rejectingAFlaggedPaymentReturnsTheFunds() {
        String account = newAccount();
        String reference = flaggedPayment(account).path("reference");
        assertThat(transactions.reject(reference).jsonPath().getString("status")).isEqualTo("REJECTED");
        assertThat(new BigDecimal(accounts.get(account).jsonPath().getString("availableBalance")))
                .isEqualByComparingTo("200000");
    }

    @Test(groups = {"regression"})
    public void searchSupportsFilteringSortingAndPagination() {
        String account = newAccount();
        for (String amount : List.of("10.00", "30.00", "20.00")) {
            transactions.create(TransactionRequest.payment(account, amount)).then().statusCode(201);
        }
        Response sorted = transactions.search(Map.of("accountNumber", account, "sort", "amount", "direction", "asc"));
        assertThat(sorted.jsonPath().getList("content.amount", BigDecimal.class))
                .usingElementComparator(BigDecimal::compareTo)
                .containsExactly(new BigDecimal("10"), new BigDecimal("20"), new BigDecimal("30"));

        Response ranged = transactions.search(Map.of("accountNumber", account, "minAmount", 15, "maxAmount", 25));
        assertThat(ranged.jsonPath().getInt("totalElements")).isEqualTo(1);

        Response paged = transactions.search(Map.of("accountNumber", account, "size", 2, "page", 1));
        assertThat(paged.jsonPath().getList("content")).hasSize(1);
        assertThat(transactions.search(Map.of("size", 5000)).jsonPath().getInt("size")).isEqualTo(100);
    }

    @Test(groups = {"regression", "critical"})
    public void idempotencyKeyReplaysTheOriginalAndRejectsADifferentPayload() {
        String account = newAccount();
        TransactionRequest request = TransactionRequest.payment(account, "40.00");
        String key = TestData.unique("idem");

        Response first = transactions.create(request, key);
        Response replay = transactions.create(request, key);
        assertThat(first.statusCode()).isEqualTo(201);
        assertThat(replay.statusCode()).isEqualTo(200);
        assertThat(replay.header("Idempotent-Replayed")).isEqualTo("true");
        assertThat(replay.jsonPath().getString("reference")).isEqualTo(first.jsonPath().getString("reference"));
        assertError(transactions.create(TransactionRequest.payment(account, "41.00"), key), 409,
                "IDEMPOTENCY_KEY_REUSED");
    }

    @Test(groups = {"regression"})
    public void batchCreatesEveryItem() {
        String account = newAccount();
        Response response = transactions.batch(List.of(TransactionRequest.payment(account, "1.00"),
                TransactionRequest.payment(account, "2.00")));
        assertThat(response.statusCode()).isEqualTo(201);
        assertThat(response.jsonPath().getList("reference")).hasSize(2);
    }
}
