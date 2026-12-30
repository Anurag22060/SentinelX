package com.sentinelx.automation.stepdefinitions;

import com.sentinelx.automation.driver.DriverManager;
import com.sentinelx.automation.utils.Diagnostics;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;

public class Hooks {

    @Before("@ui")
    public void openBrowser() {
        DriverManager.start();
    }

    @After("@ui")
    public void closeBrowser(Scenario scenario) {
        if (scenario.isFailed() && DriverManager.get() != null) Diagnostics.captureScreenshot(scenario.getName());
        DriverManager.quit();
    }
}
