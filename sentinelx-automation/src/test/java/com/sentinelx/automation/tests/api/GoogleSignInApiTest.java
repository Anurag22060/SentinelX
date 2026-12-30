package com.sentinelx.automation.tests.api;

import com.sentinelx.automation.api.Api;
import com.sentinelx.automation.base.BaseApiTest;
import com.sentinelx.automation.models.Role;
import com.sentinelx.automation.utils.JwtForger;
import com.sentinelx.automation.utils.TestData;
import io.restassured.response.Response;
import java.util.Map;
import org.testng.annotations.Test;

import static com.sentinelx.automation.assertions.ApiAssertions.assertError;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * A real Google login needs a human and a Google account, so it is not automated. These cover what the
 * API must refuse, and the account linking; claim validation is unit tested in the backend.
 */
public class GoogleSignInApiTest extends BaseApiTest {

    @Test(groups = {"regression", "negative", "critical"})
    public void aTokenNotIssuedByGoogleNeverSignsIn() {
        boolean enabled = Api.anonymous().get("/api/auth/config").then().statusCode(200)
                .extract().path("googleClientId") != null;
        Response response = Api.anonymous().body(Map.of("credential", JwtForger.wrongSignature("admin")))
                .post("/api/auth/google");
        if (enabled) {
            assertError(response, 401, "INVALID_GOOGLE_TOKEN");
        } else {
            assertError(response, 404, "GOOGLE_SIGN_IN_DISABLED");
        }
    }

    @Test(groups = {"regression", "negative"})
    public void credentialIsRequired() {
        assertError(Api.anonymous().body(Map.of("credential", " ")).post("/api/auth/google"), 400,
                "VALIDATION_FAILED");
    }

    @Test(groups = {"regression"})
    public void anEmailCanBeLinkedToOnlyOneUser() {
        String email = TestData.unique("linked") + "@gmail.com";
        Response first = createUser(email.toUpperCase());
        assertThat(first.statusCode()).isEqualTo(201);
        assertThat(first.jsonPath().getString("email")).isEqualTo(email);
        assertError(createUser(email), 409, "EMAIL_TAKEN");
        Api.as(Role.ADMIN).delete("/api/users/{id}", first.<Integer>path("id")).then().statusCode(204);
    }

    private Response createUser(String email) {
        return Api.as(Role.ADMIN).body(Map.of("username", TestData.unique("g"), "fullName", "Google User",
                "password", "Temp-Password-1", "role", "AUDITOR", "email", email)).post("/api/users");
    }
}
