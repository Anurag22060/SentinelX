package com.sentinelx.automation.pages;

import com.sentinelx.automation.components.DataTable;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/** Detection rules, users and audit trail. */
public class AdminPage extends BasePage {
    public AdminPage(WebDriver driver) {
        super(driver);
    }

    public void visit(String path) {
        navigate(path);
    }

    public boolean accessDenied() {
        return waits.visible(testId("access-denied")).isDisplayed();
    }

    public boolean rulesEditable() {
        waits.visible(testId("rule-HIGH_AMOUNT"));
        return waits.visible(By.cssSelector("[data-testid='rule-HIGH_AMOUNT'] [data-testid='rule-weight']")).isEnabled();
    }

    public void createUser(String username, String fullName, String password, String role) {
        click("new-user");
        type("user-username", username);
        type("user-fullName", fullName);
        type("user-password", password);
        select("user-role", role);
        click("user-submit");
    }

    public DataTable users() {
        return new DataTable(driver, "user");
    }

    public DataTable audit() {
        return new DataTable(driver, "audit");
    }

    public void filterAudit(String entityId) {
        type("audit-entityId", entityId);
    }
}
