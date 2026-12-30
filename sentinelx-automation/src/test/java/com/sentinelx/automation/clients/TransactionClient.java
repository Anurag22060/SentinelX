package com.sentinelx.automation.clients;

import com.sentinelx.automation.api.Api;
import com.sentinelx.automation.models.Role;
import io.qameta.allure.Step;
import io.restassured.response.Response;
import java.util.List;
import java.util.Map;

public class TransactionClient {
    private final Role role;

    public TransactionClient(Role role) {
        this.role = role;
    }

    @Step("Create transaction")
    public Response create(Object body) {
        return Api.as(role).body(body).post("/api/transactions");
    }

    @Step("Create transaction with Idempotency-Key {key}")
    public Response create(Object body, String key) {
        return Api.as(role).header("Idempotency-Key", key).body(body).post("/api/transactions");
    }

    public Response batch(List<?> items) {
        return Api.as(role).body(Map.of("transactions", items)).post("/api/transactions/batch");
    }

    public Response get(String reference) {
        return Api.as(role).get("/api/transactions/{r}", reference);
    }

    public Response search(Map<String, ?> query) {
        return Api.as(role).queryParams(query).get("/api/transactions");
    }

    @Step("Approve {reference}")
    public Response approve(String reference) {
        return Api.as(role).body(Map.of("note", "automation")).patch("/api/transactions/{r}/approve", reference);
    }

    @Step("Reject {reference}")
    public Response reject(String reference) {
        return Api.as(role).body(Map.of("note", "automation")).patch("/api/transactions/{r}/reject", reference);
    }
}
