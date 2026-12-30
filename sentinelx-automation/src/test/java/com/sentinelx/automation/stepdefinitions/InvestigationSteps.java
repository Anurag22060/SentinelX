package com.sentinelx.automation.stepdefinitions;

import com.sentinelx.automation.clients.InvestigationClient;
import com.sentinelx.automation.database.Queries;
import com.sentinelx.automation.models.Role;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import static org.assertj.core.api.Assertions.assertThat;

public class InvestigationSteps {
    private final ScenarioContext context;
    private final InvestigationClient cases = new InvestigationClient(Role.INVESTIGATOR);

    public InvestigationSteps(ScenarioContext context) {
        this.context = context;
    }

    @When("the investigator decides the alert is {string}")
    public void theInvestigatorDecides(String decision) {
        context.investigation = cases.open(context.transaction.path("alertReference")).path("reference");
        cases.status(context.investigation, "UNDER_INVESTIGATION", "").then().statusCode(200);
        cases.status(context.investigation, decision, "BDD decision").then().statusCode(200);
    }

    @Then("the reviewed transaction becomes {string} and the account is {string}")
    public void outcome(String transactionStatus, String accountStatus) {
        assertThat(Queries.transaction(context.transaction.path("reference"))).containsEntry("status", transactionStatus);
        assertThat(Queries.account(context.accountNumber)).containsEntry("status", accountStatus);
    }

    @Then("the investigation history records the decision {string}")
    public void historyRecords(String decision) {
        assertThat(Queries.investigationHistory(context.investigation))
                .extracting(row -> (String) row.get("detail"))
                .anyMatch(detail -> detail.contains("-> " + decision));
    }
}
