package com.sentinelx.automation.pages;

import com.sentinelx.automation.components.DataTable;
import org.openqa.selenium.WebDriver;

public class AccountsPage extends BasePage {
    public final DataTable table;

    public AccountsPage(WebDriver driver) {
        super(driver);
        this.table = new DataTable(driver, "account");
    }

    public AccountsPage open() {
        navigate("/accounts");
        table.awaitLoaded();
        return this;
    }

    public AccountDetailPage create(String holder, String balance) {
        click("new-account");
        type("acc-holder", holder);
        type("acc-balance", balance);
        click("acc-submit");
        AccountDetailPage detail = new AccountDetailPage(driver);
        detail.awaitTitle(holder);
        return detail;
    }

    public void search(String query) {
        type("account-search", query);
    }
}
