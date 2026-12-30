package com.sentinelx.automation.components;

import com.sentinelx.automation.pages.BasePage;
import java.util.List;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

/** Any of the application's tables, addressed by its id prefix (txn, account, alert, ...). */
public class DataTable extends BasePage {
    private final String id;

    public DataTable(WebDriver driver, String id) {
        super(driver);
        this.id = id;
    }

    private By row(String ref) {
        return By.cssSelector("[data-testid='" + id + "-row'][data-ref='" + ref + "']");
    }

    public void awaitLoaded() {
        waits.visible(By.cssSelector("[data-testid='" + id + "-table'][data-loading='false']"));
    }

    public WebElement awaitRow(String ref) {
        return waits.visible(row(ref));
    }

    /** Waits until filtering has settled on exactly this many rows. */
    public List<WebElement> awaitRowCount(int expected) {
        return waits.until(d -> {
            boolean loaded = !d.findElements(By.cssSelector("[data-testid='" + id + "-table'][data-loading='false']")).isEmpty();
            List<WebElement> rows = d.findElements(testId(id + "-row"));
            return loaded && rows.size() == expected ? rows : null;
        });
    }

    public List<WebElement> rows() {
        awaitLoaded();
        return all(id + "-row");
    }

    public void open(String ref) {
        waits.clickable(row(ref)).click();
    }

    public void clickInRow(String ref, String testId) {
        awaitRow(ref);
        waits.until(d -> d.findElement(row(ref)).findElement(testId(testId))).click();
    }
}
