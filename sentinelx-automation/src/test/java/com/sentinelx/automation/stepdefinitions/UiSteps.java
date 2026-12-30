package com.sentinelx.automation.stepdefinitions;

import com.sentinelx.automation.driver.DriverManager;
import com.sentinelx.automation.models.Role;
import com.sentinelx.automation.pages.LoginPage;
import com.sentinelx.automation.pages.TransactionsPage;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import static org.assertj.core.api.Assertions.assertThat;

public class UiSteps {
    private final ScenarioContext context;
    private TransactionsPage page;

    public UiSteps(ScenarioContext context) {
        this.context = context;
    }

    @When("the analyst opens the flagged transaction in the web application")
    public void openInBrowser() {
        String reference = context.transaction.path("reference");
        new LoginPage(DriverManager.get()).loginAs(Role.FRAUD_ANALYST);
        page = new TransactionsPage(DriverManager.get()).open();
        page.search(reference);
        page.table.awaitRowCount(1);
        page.table.open(reference);
    }

    @Then("the screen explains that rule {string} fired")
    public void explains(String rule) {
        assertThat(page.firedRules()).contains(rule);
    }

    @When("the analyst rejects it")
    public void reject() {
        page.reject();
    }

    @Then("the screen shows the status {string}")
    public void shows(String status) {
        page.awaitDetailStatus(status);
        assertThat(page.detailStatus()).isEqualTo(status);
    }
}
