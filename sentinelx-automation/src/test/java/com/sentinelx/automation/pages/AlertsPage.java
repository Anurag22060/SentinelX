package com.sentinelx.automation.pages;

import com.sentinelx.automation.components.DataTable;
import org.openqa.selenium.WebDriver;

public class AlertsPage extends BasePage {
    public final DataTable table;

    public AlertsPage(WebDriver driver) {
        super(driver);
        this.table = new DataTable(driver, "alert");
    }

    public AlertsPage open() {
        navigate("/alerts");
        table.awaitLoaded();
        return this;
    }

    public InvestigationPage investigate(String alertReference) {
        table.clickInRow(alertReference, "open-investigation");
        InvestigationPage page = new InvestigationPage(driver);
        page.awaitStatus("OPEN");
        return page;
    }
}
