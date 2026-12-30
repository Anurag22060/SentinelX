package com.sentinelx.automation.assertions;

import io.restassured.module.jsv.JsonSchemaValidator;
import io.restassured.response.Response;
import static org.assertj.core.api.Assertions.assertThat;

public final class ApiAssertions {
    private ApiAssertions() {
    }

    /** Asserts status and the stable error code of the standard error body. */
    public static void assertError(Response response, int status, String code) {
        assertThat(response.statusCode()).as("status of %s", response.asString()).isEqualTo(status);
        assertThat(response.jsonPath().getString("code")).isEqualTo(code);
        response.then().body(JsonSchemaValidator.matchesJsonSchemaInClasspath("schemas/error.json"));
    }

    public static void assertSchema(Response response, String schema) {
        response.then().body(JsonSchemaValidator.matchesJsonSchemaInClasspath("schemas/" + schema));
    }
}
