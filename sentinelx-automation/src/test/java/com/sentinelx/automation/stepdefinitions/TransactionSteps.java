package com.sentinelx.automation.stepdefinitions;

import com.sentinelx.automation.api.Api;
import com.sentinelx.automation.clients.AccountClient;
import com.sentinelx.automation.clients.InvestigationClient;
import com.sentinelx.automation.clients.TransactionClient;
import com.sentinelx.automation.database.Queries;
import com.sentinelx.automation.models.Role;
import com.sentinelx.automation.models.TransactionRequest;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.math.BigDecimal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

public class TransactionSteps {
    private final ScenarioContext context;
    private final AccountClient accounts = new AccountClient(Role.FRAUD_ANALYST);

    public TransactionSteps(ScenarioContext context) {
        this.context = context;
    }

    @Given("an active account exists")
    public void anActiveAccountExists() {
        context.accountNumber = accounts.newAccount(200_000);
    }

    @Given("the fraud detection rules are configured")
    public void rulesAreConfigured() {
        var rules = Api.as(Role.AUDITOR).get("/api/fraud/rules").jsonPath();
        assertThat(rules.getList("findAll { it.enabled }.code", String.class)).contains("HIGH_AMOUNT", "LIMIT_BREACH");
    }

    @Given("the account is frozen")
    public void theAccountIsFrozen() {
        accounts.freeze(context.accountNumber, "BDD freeze").then().statusCode(200);
    }

    @When("a transaction exceeding the configured risk threshold is created")
    public void aTransactionExceedingTheThreshold() {
        BigDecimal threshold = new BigDecimal(Api.as(Role.AUDITOR).get("/api/fraud/rules").jsonPath()
                .getString("find { it.code == 'HIGH_AMOUNT' }.threshold"));
        create(threshold.add(BigDecimal.valueOf(5000)).toPlainString(), "US");
    }

    @When("a payment of {string} is made from country {string}")
    public void aPaymentIsMade(String amount, String country) {
        create(amount, country);
    }

    private void create(String amount, String country) {
        context.transaction = new TransactionClient(context.actor)
                .create(TransactionRequest.payment(context.accountNumber, amount).withCountry(country));
        context.lastResponse = context.transaction;
    }

    @When("the {word} tries to approve the transaction")
    public void someoneTriesToApprove(String role) {
        context.lastResponse = new TransactionClient(Role.valueOf(role))
                .approve(context.transaction.path("reference"));
    }

    @Then("the transaction should be flagged")
    public void theTransactionShouldBeFlagged() {
        theStatusShouldBe("FLAGGED");
    }

    @Then("the transaction status should be {string}")
    public void theStatusShouldBe(String status) {
        assertThat(context.transaction.statusCode()).isEqualTo(201);
        assertThat(context.transaction.jsonPath().getString("status")).isEqualTo(status);
        assertThat(Queries.transaction(context.transaction.path("reference"))).containsEntry("status", status);
    }

    @Then("a fraud alert should be generated")
    public void anAlertShouldBeGenerated() {
        var alert = new InvestigationClient(Role.INVESTIGATOR).alert(context.transaction.path("alertReference"));
        assertThat(alert.statusCode()).isEqualTo(200);
        assertThat(alert.jsonPath().getString("status")).isEqualTo("OPEN");
    }

    @Then("the risk score should be visible")
    public void theRiskScoreShouldBeVisible() {
        assertThat(context.transaction.jsonPath().getInt("riskScore")).isBetween(60, 100);
        assertThat(context.transaction.jsonPath().getList("ruleHits.explanation")).isNotEmpty();
    }

    @Then("the risk score should be {int}")
    public void theRiskScoreShouldBe(int score) {
        assertThat(context.transaction.jsonPath().getInt("riskScore")).isEqualTo(score);
    }

    @Then("the request should be refused with status {int} and code {string}")
    public void refused(int status, String code) {
        assertThat(context.lastResponse.statusCode()).isEqualTo(status);
        assertThat(context.lastResponse.jsonPath().getString("code")).isEqualTo(code);
    }

    @When("a transaction is submitted with {word} set to {string}")
    public void submittedWithInvalidField(String field, String value) {
        Map<String, Object> body = new java.util.HashMap<>(Map.of("accountNumber", context.accountNumber,
                "amount", "10", "currency", "USD", "type", "PAYMENT", "merchant", "M", "country", "US",
                "deviceId", "bdd-device"));
        body.put(field, value);
        context.lastResponse = new TransactionClient(context.actor).create(body);
    }
}
