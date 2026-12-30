package com.sentinelx.automation.pages;

import org.openqa.selenium.WebDriver;

public class AccountDetailPage extends BasePage {
    public AccountDetailPage(WebDriver driver) {
        super(driver);
    }

    public AccountDetailPage open(String number) {
        navigate("/accounts/" + number);
        waits.visible(testId("account-status"));
        return this;
    }

    public String number() {
        return text("account-number");
    }

    public String status() {
        return waits.visible(testId("account-status")).getAttribute("data-value");
    }

    public void awaitStatus(String status) {
        waits.until(d -> status.equals(d.findElement(testId("account-status")).getAttribute("data-value")));
    }

    public void freeze(String reason) {
        type("status-reason", reason);
        click("freeze-btn");
        awaitStatus("FROZEN");
    }

    public void unfreeze(String reason) {
        type("status-reason", reason);
        click("unfreeze-btn");
        awaitStatus("ACTIVE");
    }

    public boolean canChangeStatus() {
        waits.visible(testId("account-status"));
        return isPresent("freeze-btn") || isPresent("unfreeze-btn");
    }
}
