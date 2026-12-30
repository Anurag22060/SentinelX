package com.sentinelx.automation.driver;

import com.sentinelx.automation.config.Config;
import java.net.URI;
import java.time.Duration;
import org.openqa.selenium.MutableCapabilities;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.openqa.selenium.remote.RemoteWebDriver;

public final class DriverFactory {
    private DriverFactory() {
    }

    public static WebDriver create() {
        String browser = Config.get("browser").toLowerCase();
        MutableCapabilities options = options(browser);
        String remote = Config.get("selenium.url");
        WebDriver driver;
        try {
            driver = !remote.isBlank() ? new RemoteWebDriver(URI.create(remote).toURL(), options)
                    : switch (browser) {
                        case "firefox" -> new FirefoxDriver((FirefoxOptions) options);
                        case "edge" -> new EdgeDriver((EdgeOptions) options);
                        default -> new ChromeDriver((ChromeOptions) options);
                    };
        } catch (java.net.MalformedURLException e) {
            throw new IllegalArgumentException("Invalid selenium.url: " + remote, e);
        }
        // Explicit waits only: mixing them with implicit waits makes timeouts unpredictable.
        driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(30));
        return driver;
    }

    private static MutableCapabilities options(String browser) {
        return switch (browser) {
            case "firefox" -> {
                FirefoxOptions o = new FirefoxOptions();
                if (Config.headless()) o.addArguments("-headless");
                o.addArguments("--width=1440", "--height=900");
                yield o;
            }
            case "edge" -> {
                EdgeOptions o = new EdgeOptions();
                if (Config.headless()) o.addArguments("--headless=new");
                o.addArguments("--window-size=1440,900");
                yield o;
            }
            case "chrome" -> {
                ChromeOptions o = new ChromeOptions();
                if (Config.headless()) o.addArguments("--headless=new");
                o.addArguments("--window-size=1440,900", "--no-sandbox", "--disable-dev-shm-usage");
                yield o;
            }
            default -> throw new IllegalArgumentException("Unsupported browser: " + browser);
        };
    }
}
