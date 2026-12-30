package com.sentinelx.automation.utils;

import com.sentinelx.automation.config.Config;
import java.util.function.Function;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

/** The only synchronisation mechanism used by the UI framework. */
public final class Waits {
    private final WebDriver driver;

    public Waits(WebDriver driver) {
        this.driver = driver;
    }

    public <T> T until(Function<WebDriver, T> condition) {
        WebDriverWait wait = new WebDriverWait(driver, Config.timeout());
        wait.ignoring(StaleElementReferenceException.class);
        return wait.until(condition);
    }

    public WebElement visible(By locator) {
        return until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    public WebElement clickable(By locator) {
        return until(ExpectedConditions.elementToBeClickable(locator));
    }

    public void gone(By locator) {
        until(ExpectedConditions.invisibilityOfElementLocated(locator));
    }
}
