package com.sentinelx.automation.clients;

import com.sentinelx.automation.api.Api;
import com.sentinelx.automation.models.AccountRequest;
import com.sentinelx.automation.models.Role;
import com.sentinelx.automation.utils.TestData;
import io.qameta.allure.Step;
import io.restassured.response.Response;
import java.util.Map;

public class AccountClient {
    private final Role role;

    public AccountClient(Role role) {
        this.role = role;
    }

    @Step("Create account")
    public Response create(Object body) {
        return Api.as(role).body(body).post("/api/accounts");
    }

    /** Arrange helper: a fresh funded account, returning its number. */
    public String newAccount(long balance) {
        return create(AccountRequest.funded(TestData.unique("Auto"), balance))
                .then().statusCode(201).extract().path("accountNumber");
    }

    public Response get(String number) {
        return Api.as(role).get("/api/accounts/{n}", number);
    }

    public Response search(Map<String, ?> query) {
        return Api.as(role).queryParams(query).get("/api/accounts");
    }

    public Response update(String number, Object body) {
        return Api.as(role).body(body).put("/api/accounts/{n}", number);
    }

    @Step("Freeze account {number}")
    public Response freeze(String number, String reason) {
        return Api.as(role).body(Map.of("reason", reason)).post("/api/accounts/{n}/freeze", number);
    }

    @Step("Unfreeze account {number}")
    public Response unfreeze(String number, String reason) {
        return Api.as(role).body(Map.of("reason", reason)).post("/api/accounts/{n}/unfreeze", number);
    }

    public Response close(String number) {
        return Api.as(role).delete("/api/accounts/{n}", number);
    }
}
