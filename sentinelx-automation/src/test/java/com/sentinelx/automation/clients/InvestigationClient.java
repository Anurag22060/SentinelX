package com.sentinelx.automation.clients;

import com.sentinelx.automation.api.Api;
import com.sentinelx.automation.models.Role;
import io.qameta.allure.Step;
import io.restassured.response.Response;
import java.util.Map;

public class InvestigationClient {
    private final Role role;

    public InvestigationClient(Role role) {
        this.role = role;
    }

    public Response alert(String reference) {
        return Api.as(role).get("/api/alerts/{r}", reference);
    }

    public Response alerts(Map<String, ?> query) {
        return Api.as(role).queryParams(query).get("/api/alerts");
    }

    public Response investigations(Map<String, ?> query) {
        return Api.as(role).queryParams(query).get("/api/investigations");
    }

    @Step("Open investigation for alert {alertReference}")
    public Response open(String alertReference) {
        return Api.as(role).body(Map.of("alertReference", alertReference)).post("/api/investigations");
    }

    public Response get(String reference) {
        return Api.as(role).get("/api/investigations/{r}", reference);
    }

    public Response assign(String reference, String assignee) {
        return Api.as(role).body(Map.of("assignee", assignee)).patch("/api/investigations/{r}/assignee", reference);
    }

    public Response note(String reference, String note) {
        return Api.as(role).body(Map.of("note", note)).post("/api/investigations/{r}/notes", reference);
    }

    public Response priority(String reference, String priority) {
        return Api.as(role).body(Map.of("priority", priority)).patch("/api/investigations/{r}/priority", reference);
    }

    @Step("Move investigation {reference} to {status}")
    public Response status(String reference, String status, String comment) {
        return Api.as(role).body(Map.of("status", status, "comment", comment))
                .patch("/api/investigations/{r}/status", reference);
    }
}
