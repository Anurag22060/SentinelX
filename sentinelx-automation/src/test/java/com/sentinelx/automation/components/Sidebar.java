package com.sentinelx.automation.components;

import com.sentinelx.automation.pages.BasePage;
import org.openqa.selenium.WebDriver;

public class Sidebar extends BasePage {
    public Sidebar(WebDriver driver) {
        super(driver);
    }

    public void goTo(String section) {
        click("nav-" + section);
    }

    public boolean shows(String section) {
        waits.visible(testId("nav-dashboard"));
        return isPresent("nav-" + section);
    }

    public String currentRole() {
        return waits.visible(testId("current-role")).getAttribute("data-value");
    }

    public void signOut() {
        click("logout");
    }

    public void toggleTheme() {
        click("theme-toggle");
    }
}
