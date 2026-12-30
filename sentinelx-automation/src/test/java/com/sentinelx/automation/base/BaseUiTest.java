package com.sentinelx.automation.base;

import com.sentinelx.automation.components.Sidebar;
import com.sentinelx.automation.components.Toast;
import com.sentinelx.automation.driver.DriverManager;
import com.sentinelx.automation.models.Role;
import com.sentinelx.automation.pages.LoginPage;
import org.openqa.selenium.WebDriver;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;

public abstract class BaseUiTest {

    @BeforeMethod(alwaysRun = true)
    public void startBrowser() {
        DriverManager.start();
    }

    @AfterMethod(alwaysRun = true)
    public void stopBrowser() {
        DriverManager.quit();
    }

    protected WebDriver driver() {
        return DriverManager.get();
    }

    protected void loginAs(Role role) {
        new LoginPage(driver()).loginAs(role);
    }

    protected Sidebar sidebar() {
        return new Sidebar(driver());
    }

    protected Toast toast() {
        return new Toast(driver());
    }
}
