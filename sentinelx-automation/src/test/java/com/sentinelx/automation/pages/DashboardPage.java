package com.sentinelx.automation.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public class DashboardPage extends BasePage {
    public DashboardPage(WebDriver driver) {
        super(driver);
    }

    /** Waits for the figure to be loaded (a dash is shown until then). */
    public long stat(String name) {
        return waits.until(d -> {
            String value = d.findElement(testId("stat-" + name)).getText().replaceAll("[$,]", "");
            return value.matches("\\d+(\\.\\d+)?") ? (long) Double.parseDouble(value) : null;
        });
    }

    public void selectRange(int days) {
        click("range-" + days);
    }

    public String fromDate() {
        return waits.visible(testId("filter-from")).getAttribute("value");
    }

    /** True once the chart has drawn its SVG. */
    public boolean chartRendered(String chart) {
        return waits.visible(By.cssSelector("[data-testid='" + chart + "'] svg.recharts-surface")).isDisplayed();
    }

    public int securityEventCount() {
        waits.visible(testId("security-event"));
        return all("security-event").size();
    }

    public long riskCount(String level) {
        return Long.parseLong(text("risk-" + level));
    }
}
