package com.sentinelx.automation.api;

import com.sentinelx.automation.config.Config;
import com.sentinelx.automation.models.Role;
import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.config.JsonConfig;
import io.restassured.config.LogConfig;
import io.restassured.config.RestAssuredConfig;
import io.restassured.filter.log.LogDetail;
import io.restassured.http.ContentType;
import io.restassured.path.json.config.JsonPathConfig;
import io.restassured.specification.RequestSpecification;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static io.restassured.RestAssured.given;

/** Request specifications and cached logins. Every call is attached to the Allure report. */
public final class Api {
    private static final Map<Role, String> TOKENS = new ConcurrentHashMap<>();
    private static final RestAssuredConfig CONFIG = RestAssuredConfig.config()
            .jsonConfig(JsonConfig.jsonConfig().numberReturnType(JsonPathConfig.NumberReturnType.BIG_DECIMAL))
            .logConfig(LogConfig.logConfig()
                    .enableLoggingOfRequestAndResponseIfValidationFails(LogDetail.ALL)
                    .blacklistHeader("Authorization"));

    private Api() {
    }

    public static RequestSpecification anonymous() {
        return given().spec(new RequestSpecBuilder()
                .setBaseUri(Config.apiUrl())
                .setContentType(ContentType.JSON)
                .setConfig(CONFIG)
                .addFilter(new AllureRestAssured())
                .build());
    }

    public static RequestSpecification withToken(String token) {
        return anonymous().header("Authorization", "Bearer " + token);
    }

    public static RequestSpecification as(Role role) {
        return withToken(token(role));
    }

    public static String token(Role role) {
        return TOKENS.computeIfAbsent(role, r -> login(r.username(), Config.seedPassword()));
    }

    private static String login(String username, String password) {
        return anonymous().body(Map.of("username", username, "password", password))
                .post("/api/auth/login")
                .then().statusCode(200)
                .extract().path("token");
    }
}
