package com.sentinelx.automation.pages;

import com.sentinelx.automation.config.Config;
import com.sentinelx.automation.models.Role;
import org.openqa.selenium.WebDriver;

public class LoginPage extends BasePage {
    public LoginPage(WebDriver driver) {
        super(driver);
    }

    public LoginPage open() {
        navigate("/login");
        return this;
    }

    public void submit(String username, String password) {
        type("login-username", username);
        type("login-password", password);
        click("login-submit");
    }

    public DashboardPage loginAs(Role role) {
        open();
        submit(role.username(), Config.seedPassword());
        DashboardPage dashboard = new DashboardPage(driver);
        dashboard.awaitTitle("Intelligence dashboard");
        return dashboard;
    }

    public String error() {
        return text("login-error");
    }

    public boolean isShown() {
        return waits.visible(testId("login-submit")).isDisplayed();
    }
}
