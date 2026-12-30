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

public class LoginUiTest extends BaseUiTest {

    @DataProvider
    public Object[][] roles() {
        return new Object[][]{{Role.ADMIN}, {Role.FRAUD_ANALYST}, {Role.INVESTIGATOR}, {Role.AUDITOR}};
    }

    @Test(dataProvider = "roles", groups = {"regression"})
    public void eachRoleReachesTheDashboard(Role role) {
        loginAs(role);
        assertThat(sidebar().currentRole()).isEqualTo(role.name());
    }

    @Test(groups = {"smoke", "regression", "negative"})
    public void wrongPasswordShowsAnError() {
        LoginPage login = new LoginPage(driver()).open();
        login.submit("analyst", "definitely-wrong");
        assertThat(login.error()).contains("Invalid username or password");
    }

    @Test(groups = {"smoke", "regression"})
    public void signOutReturnsToLoginAndProtectsPages() {
        loginAs(Role.FRAUD_ANALYST);
        sidebar().signOut();
        assertThat(new LoginPage(driver()).isShown()).isTrue();

        driver().get(Config.baseUrl() + "/transactions");
        assertThat(new LoginPage(driver()).isShown()).isTrue();
    }
}
