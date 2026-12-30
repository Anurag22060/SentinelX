package com.sentinelx.automation.pages;

import com.sentinelx.automation.components.DataTable;
import com.sentinelx.automation.models.TransactionRequest;
import java.util.List;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public class TransactionsPage extends BasePage {
    public final DataTable table;

    public TransactionsPage(WebDriver driver) {
        super(driver);
        this.table = new DataTable(driver, "txn");
    }

    public TransactionsPage open() {
        navigate("/transactions");
        table.awaitLoaded();
        return this;
    }

    public void search(String query) {
        type("txn-search", query);
    }

    public void filterStatus(String status) {
        select("txn-status-filter", status);
    }

    public boolean canCreate() {
        awaitTitle("Transactions");
        return isPresent("new-transaction");
    }

    /** Fills and submits the form; the detail dialog opens on success. */
    public void create(TransactionRequest t) {
        click("new-transaction");
        type("txn-account", t.accountNumber());
        type("txn-amount", t.amount().toPlainString());
        select("txn-currency", t.currency());
        select("txn-type", t.type());
        type("txn-merchant", t.merchant());
        type("txn-country", t.country());
        type("txn-device", t.deviceId());
        click("txn-submit");
    }

    public String formError() {
        return text("form-error");
    }

    public String detailStatus() {
        return waits.visible(testId("detail-status")).getAttribute("data-value");
    }

    public void awaitDetailStatus(String status) {
        waits.until(d -> status.equals(d.findElement(testId("detail-status")).getAttribute("data-value")));
    }

    public int detailRiskScore() {
        return Integer.parseInt(waits.visible(testId("detail-risk-score")).getAttribute("data-value"));
    }

    public List<String> firedRules() {
        waits.visible(testId("txn-detail"));
        return driver.findElements(testId("detail-rule-hit")).stream().map(e -> e.getAttribute("data-rule")).toList();
    }

    public void approve() {
        click("approve-btn");
    }

    public void reject() {
        click("reject-btn");
    }

    public boolean decisionButtonsShown() {
        waits.visible(testId("txn-detail"));
        return !driver.findElements(By.cssSelector("[data-testid='approve-btn'], [data-testid='reject-btn']")).isEmpty();
    }
}
