package com.sentinelx.automation.utils;

import com.sentinelx.automation.config.Config;
import com.sentinelx.automation.driver.DriverManager;
import io.qameta.allure.Allure;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Diagnostics {
    private static final Logger LOG = LoggerFactory.getLogger(Diagnostics.class);

    private Diagnostics() {
    }

    public static void captureScreenshot(String name) {
        WebDriver driver = DriverManager.get();
        try {
            byte[] png = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
            Path file = Path.of("target", "screenshots", name.replaceAll("[^A-Za-z0-9._-]", "_") + ".png");
            Files.createDirectories(file.getParent());
            Files.write(file, png);
            Allure.addAttachment(name, "image/png", new ByteArrayInputStream(png), ".png");
            Allure.addAttachment("Page URL", driver.getCurrentUrl());
        } catch (IOException | RuntimeException e) {
            LOG.warn("Could not capture screenshot for {}: {}", name, e.toString());
        }
    }

    /** Environment panel and failure categories for the Allure report. */
    public static synchronized void writeReportMetadata(String suite) {
        Path results = Path.of(System.getProperty("allure.results.directory", "target/allure-results"));
        String environment = """
                Suite=%s
                Web=%s
                API=%s
                Browser=%s
                Headless=%s
                Java=%s
                OS=%s
                """.formatted(suite, Config.baseUrl(), Config.apiUrl(), Config.get("browser"), Config.headless(),
                System.getProperty("java.version"), System.getProperty("os.name"));
        try (InputStream categories = Diagnostics.class.getResourceAsStream("/categories.json")) {
            Files.createDirectories(results);
            Files.writeString(results.resolve("environment.properties"), environment.replace("\\", "/"),
                    StandardCharsets.UTF_8);
            Files.copy(categories, results.resolve("categories.json"), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            LOG.warn("Could not write report metadata: {}", e.toString());
        }
    }
}
