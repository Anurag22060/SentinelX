package com.sentinelx.automation.tools;

import com.sentinelx.automation.base.BaseUiTest;
import com.sentinelx.automation.clients.InvestigationClient;
import com.sentinelx.automation.driver.DriverManager;
import com.sentinelx.automation.models.Role;
import com.sentinelx.automation.pages.*;
import com.sentinelx.automation.utils.Waits;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.testng.annotations.Test;

/**
 * Regenerates docs/screenshots from a running application with demo data. Not part of any test suite:
 * mvn verify -Dsuite=screenshots -Dtags=@none
 */
public class ScreenshotTour extends BaseUiTest {
    private static final Path OUT = Path.of("..", "docs", "screenshots");

    private void shoot(String name) throws IOException {
        // Recharts and meters animate in; wait until no CSS or SVG geometry changes between two polls.
        String[] previous = {""};
        new Waits(driver()).until(d -> {
            String now = (String) ((org.openqa.selenium.JavascriptExecutor) d).executeScript(
                    "return [...document.querySelectorAll('svg path, .meter-fill')]"
                            + ".map(e => e.getAttribute('d') || e.getBoundingClientRect().width).join()"
                            + " + document.querySelectorAll('[data-loading=true]').length");
            boolean stable = now.equals(previous[0]);
            previous[0] = now;
            return stable;
        });
        Files.createDirectories(OUT);
        Files.write(OUT.resolve(name + ".png"), ((TakesScreenshot) DriverManager.get()).getScreenshotAs(OutputType.BYTES));
    }

    @Test
    public void capture() throws IOException {
        new LoginPage(driver()).open().isShown();
        shoot("01-login");

        DashboardPage dashboard = new LoginPage(driver()).loginAs(Role.ADMIN);
        dashboard.stat("total-transactions");
        dashboard.securityEventCount();
        shoot("02-dashboard");

        TransactionsPage transactions = new TransactionsPage(driver()).open();
        transactions.filterStatus("BLOCKED");
        transactions.table.awaitLoaded();
        shoot("03-transactions");
        transactions.table.open(transactions.table.rows().getFirst().getAttribute("data-ref"));
        transactions.firedRules();
        shoot("04-transaction-explanation");

        new AlertsPage(driver()).open();
        shoot("05-fraud-alerts");

        InvestigationClient cases = new InvestigationClient(Role.INVESTIGATOR);
        String reference = cases.investigations(Map.of("status", "OPEN")).path("content[0].reference");
        cases.status(reference, "UNDER_INVESTIGATION", "Reviewing device and location history");
        cases.note(reference, "Customer contacted; awaiting confirmation of the purchase");
        new InvestigationPage(driver()).open(reference);
        shoot("06-investigation");

        AccountsPage accounts = new AccountsPage(driver()).open();
        shoot("07-accounts");
        accounts.table.open(accounts.table.rows().getFirst().getAttribute("data-ref"));
        new AccountDetailPage(driver()).status();
        shoot("08-account-profile");

        AdminPage admin = new AdminPage(driver());
        admin.visit("/rules");
        admin.rulesEditable();
        shoot("09-detection-rules");

        admin.visit("/");
        sidebar().toggleTheme();
        dashboard.stat("total-transactions");
        shoot("10-dashboard-light");
    }
}
