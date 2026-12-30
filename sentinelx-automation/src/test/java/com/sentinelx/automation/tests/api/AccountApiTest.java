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

public class AccountApiTest extends BaseApiTest {

    @Test(groups = {"smoke", "regression"})
    public void createdAccountIsActiveAndMatchesSchema() {
        Response response = accounts.create(AccountRequest.funded("Schema Holder", 5000));
        assertThat(response.statusCode()).isEqualTo(201);
        assertSchema(response, "account.json");
        assertThat(response.jsonPath().getString("status")).isEqualTo("ACTIVE");
        assertThat(response.jsonPath().getString("riskLevel")).isEqualTo("LOW");
    }

    @DataProvider
    public Object[][] invalidAccounts() {
        return TestData.provider("invalid-accounts.json");
    }

    @Test(dataProvider = "invalidAccounts", groups = {"regression", "negative"})
    public void invalidAccountPayloadsAreRejected(Map<String, Object> row) {
        Response response = accounts.create(row.get("payload"));
        assertError(response, 400, "VALIDATION_FAILED");
        assertThat(response.jsonPath().getList("fieldErrors.field", String.class)).contains((String) row.get("field"));
    }

    @Test(groups = {"regression", "negative"})
    public void singleLimitAboveDailyLimitIsABusinessError() {
        assertError(accounts.create(new AccountRequest("Limits", "USD", BigDecimal.TEN, new BigDecimal("500"),
                new BigDecimal("100"), "US")), 422, "INVALID_LIMITS");
    }

    @Test(groups = {"regression", "negative"})
    public void unknownAccountReturns404() {
        assertError(accounts.get("SX0000000000"), 404, "NOT_FOUND");
    }

    @Test(groups = {"regression"})
    public void putReplacesEditableFields() {
        String number = newAccount();
        Response response = accounts.update(number, Map.of("holderName", "Renamed Holder",
                "singleTxnLimit", 1000, "dailyLimit", 2000, "homeCountry", "GB"));
        response.then().statusCode(200);
        assertThat(response.jsonPath().getString("holderName")).isEqualTo("Renamed Holder");
        assertThat(accounts.get(number).jsonPath().getString("homeCountry")).isEqualTo("GB");
    }

    @Test(groups = {"regression", "negative"})
    public void freezeAndUnfreezeEnforceTheCurrentState() {
        String number = newAccount();
        assertError(accounts.unfreeze(number, "not frozen"), 409, "NOT_FROZEN");
        accounts.freeze(number, "review").then().statusCode(200);
        assertError(accounts.freeze(number, "again"), 409, "ALREADY_FROZEN");
        accounts.unfreeze(number, "cleared").then().statusCode(200);
    }

    @Test(groups = {"regression"})
    public void onlyAnEmptyAccountCanBeClosedAndOnlyByAnAdmin() {
        AccountClient admin = new AccountClient(Role.ADMIN);
        assertError(admin.close(newAccount()), 422, "ACCOUNT_NOT_EMPTY");

        String empty = accounts.newAccount(0);
        assertError(accounts.close(empty), 403, "ACCESS_DENIED");
        admin.close(empty).then().statusCode(204);
        assertThat(accounts.get(empty).jsonPath().getString("status")).isEqualTo("CLOSED");
    }

    @Test(groups = {"regression"})
    public void searchFiltersByHolderAndPaginates() {
        String holder = TestData.unique("Paged");
        for (int i = 0; i < 3; i++) accounts.create(AccountRequest.funded(holder, 10)).then().statusCode(201);

        Response first = accounts.search(Map.of("query", holder, "size", 2, "page", 0));
        assertThat(first.jsonPath().getInt("totalElements")).isEqualTo(3);
        assertThat(first.jsonPath().getInt("totalPages")).isEqualTo(2);
        assertThat(first.jsonPath().getList("content")).hasSize(2);
        assertThat(accounts.search(Map.of("query", holder, "size", 2, "page", 1)).jsonPath().getList("content"))
                .hasSize(1);
    }

    @Test(groups = {"regression", "negative"})
    public void unsupportedMethodReturns405() {
        assertError(Api.as(Role.ADMIN).patch("/api/accounts/{n}", newAccount()), 405, "METHOD_NOT_ALLOWED");
    }
}
