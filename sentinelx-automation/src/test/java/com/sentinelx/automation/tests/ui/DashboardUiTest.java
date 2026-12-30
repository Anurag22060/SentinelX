package com.sentinelx.automation.tests.ui;

import com.sentinelx.automation.base.BaseUiTest;
import com.sentinelx.automation.clients.*;
import com.sentinelx.automation.config.Config;
import com.sentinelx.automation.models.*;
import com.sentinelx.automation.pages.*;
import com.sentinelx.automation.utils.TestData;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import static org.assertj.core.api.Assertions.assertThat;

public class DashboardUiTest extends BaseUiTest {

    @Test(groups = {"smoke", "regression"})
    public void figuresAndChartsAreRendered() {
        DashboardPage dashboard = new LoginPage(driver()).loginAs(Role.ADMIN);
        assertThat(dashboard.stat("total-transactions")).isPositive();
        assertThat(dashboard.stat("total-value")).isPositive();
        assertThat(dashboard.chartRendered("chart-volume")).isTrue();
        assertThat(dashboard.chartRendered("chart-fraud")).isTrue();
        assertThat(dashboard.securityEventCount()).isPositive();
    }

    @Test(groups = {"regression"})
    public void dateRangePresetChangesTheFilter() {
        DashboardPage dashboard = new LoginPage(driver()).loginAs(Role.ADMIN);
        String thirtyDays = dashboard.fromDate();
        dashboard.selectRange(7);
        assertThat(dashboard.fromDate()).isGreaterThan(thirtyDays);
    }

    @Test(groups = {"regression"})
    public void themeCanBeSwitched() {
        loginAs(Role.ADMIN);
        sidebar().toggleTheme();
        assertThat(driver().findElement(org.openqa.selenium.By.tagName("html")).getAttribute("data-theme"))
                .isEqualTo("light");
    }
}
