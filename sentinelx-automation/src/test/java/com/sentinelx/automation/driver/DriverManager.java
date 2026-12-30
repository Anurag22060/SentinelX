package com.sentinelx.automation.driver;

import org.openqa.selenium.WebDriver;

/** One browser per thread, which is what makes parallel UI execution safe. */
public final class DriverManager {
    private static final ThreadLocal<WebDriver> DRIVER = new ThreadLocal<>();

    private DriverManager() {
    }

    public static WebDriver start() {
        DRIVER.set(DriverFactory.create());
        return DRIVER.get();
    }

    public static WebDriver get() {
        return DRIVER.get();
    }

    public static void quit() {
        WebDriver driver = DRIVER.get();
        if (driver != null) {
            try {
                driver.quit();
            } finally {
                DRIVER.remove();
            }
        }
    }
}
