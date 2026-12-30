package com.sentinelx.automation.stepdefinitions;

import com.sentinelx.automation.models.Role;
import io.restassured.response.Response;

/** State shared by the step classes of one scenario (created per scenario by PicoContainer). */
public class ScenarioContext {
    String accountNumber;
    Response transaction;
    Response lastResponse;
    String investigation;
    Role actor = Role.FRAUD_ANALYST;
}
