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
import com.sentinelx.automation.utils.JwtForger;

public class AuthApiTest extends BaseApiTest {

    @DataProvider
    public Object[][] roles() {
        return Arrays.stream(Role.values()).map(r -> new Object[]{r}).toArray(Object[][]::new);
    }

    @Test(dataProvider = "roles", groups = {"smoke", "regression"})
    public void eachRoleCanSignInAndReadItsProfile(Role role) {
        Response login = Api.anonymous()
                .body(Map.of("username", role.username(), "password", Config.seedPassword()))
                .post("/api/auth/login");
        assertThat(login.statusCode()).isEqualTo(200);
        assertSchema(login, "login.json");
        assertThat(login.jsonPath().getString("user.role")).isEqualTo(role.name());

        Response me = Api.withToken(login.path("token")).get("/api/auth/me");
        assertThat(me.statusCode()).isEqualTo(200);
        assertThat(me.jsonPath().getString("username")).isEqualTo(role.username());
    }

    @DataProvider
    public Object[][] badCredentials() {
        return new Object[][]{{"analyst", "wrong-password"}, {"no-such-user", "whatever-123"},
                {"admin' OR '1'='1", "x"}};
    }

    @Test(dataProvider = "badCredentials", groups = {"regression", "negative"})
    public void badCredentialsAreRejectedWithoutRevealingWhich(String username, String password) {
        Response response = Api.anonymous().body(Map.of("username", username, "password", password))
                .post("/api/auth/login");
        assertError(response, 401, "BAD_CREDENTIALS");
        assertThat(response.jsonPath().getString("message")).isEqualTo("Invalid username or password");
    }

    @Test(groups = {"regression", "negative"})
    public void missingPasswordFailsValidation() {
        Response response = Api.anonymous().body(Map.of("username", "analyst")).post("/api/auth/login");
        assertError(response, 400, "VALIDATION_FAILED");
        assertThat(response.jsonPath().getList("fieldErrors.field")).containsExactly("password");
    }

    @Test(groups = {"smoke", "regression", "negative", "critical"})
    public void protectedEndpointRequiresAToken() {
        Response response = Api.anonymous().get("/api/transactions");
        assertError(response, 401, "UNAUTHENTICATED");
        assertThat(response.header("WWW-Authenticate")).isEqualTo("Bearer");
    }

    @DataProvider
    public Object[][] badTokens() {
        return new Object[][]{
                {"expired", JwtForger.expired("admin"), "TOKEN_EXPIRED"},
                {"forged signature", JwtForger.wrongSignature("admin"), "INVALID_TOKEN"},
                {"garbage", "not.a.jwt", "INVALID_TOKEN"}};
    }

    @Test(dataProvider = "badTokens", groups = {"regression", "negative", "critical"})
    public void unusableTokensAreRejected(String description, String token, String code) {
        assertError(Api.withToken(token).get("/api/auth/me"), 401, code);
    }

    @Test(groups = {"regression"})
    public void responsesCarrySecurityHeaders() {
        Api.as(Role.ADMIN).get("/api/auth/me").then()
                .statusCode(200)
                .contentType("application/json")
                .header("X-Content-Type-Options", "nosniff")
                .header("X-Frame-Options", "DENY")
                .header("Cache-Control", org.hamcrest.Matchers.containsString("no-store"));
    }
}
