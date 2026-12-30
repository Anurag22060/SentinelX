package com.sentinelx.automation.pages;

import com.sentinelx.automation.config.Config;
import com.sentinelx.automation.utils.Waits;
import java.util.List;
import org.openqa.selenium.*;

public abstract class BasePage {
    protected final WebDriver driver;
    protected final Waits waits;

    protected BasePage(WebDriver driver) {
        this.driver = driver;
        this.waits = new Waits(driver);
    }

    /** The application exposes data-testid attributes as its automation contract. */
    public static By testId(String id) {
        return By.cssSelector("[data-testid='" + id + "']");
    }

    protected void navigate(String path) {
        driver.get(Config.baseUrl() + path);
    }

    protected void click(String id) {
        waits.clickable(testId(id)).click();
    }

    protected void type(String id, String value) {
        WebElement field = waits.visible(testId(id));
        // Select-all then type: WebElement.clear() does not notify React.
        field.sendKeys(Keys.chord(Keys.CONTROL, "a"), Keys.BACK_SPACE);
        field.sendKeys(value);
    }

    protected void select(String id, String value) {
        // Matches the DOM value, which also covers <option>TEXT</option>, and waits for options loaded later.
        waits.until(d -> d.findElement(testId(id)).findElements(By.tagName("option")).stream()
                .filter(o -> value.equals(o.getDomProperty("value")))
                .findFirst().orElse(null)).click();
    }

    protected String text(String id) {
        return waits.visible(testId(id)).getText();
    }

    protected boolean isPresent(String id) {
        return !driver.findElements(testId(id)).isEmpty();
    }

    public String title() {
        return text("page-title");
    }

    public void awaitTitle(String expected) {
        waits.until(d -> expected.equals(d.findElement(testId("page-title")).getText()));
    }

    protected List<WebElement> all(String id) {
        return driver.findElements(testId(id));
    }
}
