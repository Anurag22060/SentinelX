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

import io.restassured.http.Method;

/** Role matrix: who is refused at each sensitive endpoint, and who may read. */
public class AuthorizationApiTest extends BaseApiTest {

    @DataProvider(parallel = true)
    public Object[][] forbidden() {
        return TestData.rows("forbidden-operations.json").stream()
                .map(r -> new Object[]{Role.valueOf((String) r.get("role")), r.get("method"), r.get("path"), r.get("body")})
                .toArray(Object[][]::new);
    }

    @Test(dataProvider = "forbidden", groups = {"regression", "negative", "critical"})
    public void roleIsRefused(Role role, String method, String path, Object body) {
        var request = Api.as(role);
        if (body != null) request.body(body);
        assertError(request.request(Method.valueOf(method), path), 403, "ACCESS_DENIED");
    }

    @Test(groups = {"regression"})
    public void auditorHasReadAccess() {
        for (String path : List.of("/api/transactions", "/api/accounts", "/api/alerts", "/api/investigations",
                "/api/audit-logs", "/api/analytics/summary")) {
            Api.as(Role.AUDITOR).get(path).then().statusCode(200);
        }
    }
}
