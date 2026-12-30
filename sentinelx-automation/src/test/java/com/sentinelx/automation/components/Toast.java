package com.sentinelx.automation.components;

import com.sentinelx.automation.pages.BasePage;
import org.openqa.selenium.WebDriver;

public class Toast extends BasePage {
    public Toast(WebDriver driver) {
        super(driver);
    }

    /** Waits for a toast of the given kind ("success" or "error") containing the text. */
    public String await(String kind, String fragment) {
        return waits.until(d -> d.findElements(testId("toast")).stream()
                .filter(t -> kind.equals(t.getAttribute("data-kind")) && t.getText().contains(fragment))
                .map(t -> t.getText()).findFirst().orElse(null));
    }
}
