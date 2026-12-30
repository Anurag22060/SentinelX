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

import com.sentinelx.automation.config.Config;

public class UserApiTest extends BaseApiTest {

    private static Map<String, Object> newUser(String username) {
        return Map.of("username", username, "fullName", "Temp User", "password", "Temp-Password-1",
                "role", "AUDITOR");
    }

    @Test(groups = {"regression"})
    public void adminCanCreateUpdateAndDeactivateAUser() {
        String username = TestData.unique("user");
        Response created = Api.as(Role.ADMIN).body(newUser(username)).post("/api/users");
        assertThat(created.statusCode()).isEqualTo(201);
        assertThat(created.asString()).doesNotContain("password");
        int id = created.path("id");

        String token = Api.anonymous().body(Map.of("username", username, "password", "Temp-Password-1"))
                .post("/api/auth/login").path("token");
        Api.withToken(token).get("/api/auth/me").then().statusCode(200);

        Api.as(Role.ADMIN).body(Map.of("fullName", "Renamed", "role", "INVESTIGATOR", "enabled", true))
                .put("/api/users/{id}", id).then().statusCode(200);
        assertThat(Api.withToken(token).get("/api/auth/me").jsonPath().getString("role")).isEqualTo("INVESTIGATOR");

        Api.as(Role.ADMIN).delete("/api/users/{id}", id).then().statusCode(204);
        // A token issued before deactivation stops working immediately.
        assertError(Api.withToken(token).get("/api/auth/me"), 401, "INVALID_TOKEN");
    }

    @Test(groups = {"regression", "negative"})
    public void duplicateUsernameAndWeakPasswordAreRejected() {
        assertError(Api.as(Role.ADMIN).body(newUser("admin")).post("/api/users"), 409, "USERNAME_TAKEN");
        assertError(Api.as(Role.ADMIN).body(Map.of("username", TestData.unique("u"), "fullName", "x",
                "password", "short", "role", "ADMIN")).post("/api/users"), 400, "VALIDATION_FAILED");
    }

    @Test(groups = {"regression", "negative"})
    public void adminCannotDeactivateThemselves() {
        int id = Api.as(Role.ADMIN).get("/api/auth/me").path("id");
        assertError(Api.as(Role.ADMIN).delete("/api/users/{id}", id), 422, "SELF_MODIFICATION");
        Api.anonymous().body(Map.of("username", "admin", "password", Config.seedPassword()))
                .post("/api/auth/login").then().statusCode(200);
    }
}
