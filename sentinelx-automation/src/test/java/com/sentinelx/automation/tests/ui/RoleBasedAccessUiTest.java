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

public class RoleBasedAccessUiTest extends BaseUiTest {

    @DataProvider
    public Object[][] navigation() {
        return new Object[][]{
                {Role.ADMIN, true, true}, {Role.FRAUD_ANALYST, false, false},
                {Role.INVESTIGATOR, false, false}, {Role.AUDITOR, false, true}};
    }

    @Test(dataProvider = "navigation", groups = {"regression", "critical"})
    public void menuMatchesTheRole(Role role, boolean users, boolean audit) {
        loginAs(role);
        assertThat(sidebar().shows("users")).isEqualTo(users);
        assertThat(sidebar().shows("audit")).isEqualTo(audit);
    }

    @Test(groups = {"smoke", "regression", "negative"})
    public void typingARestrictedUrlIsRefused() {
        loginAs(Role.FRAUD_ANALYST);
        AdminPage admin = new AdminPage(driver());
        admin.visit("/users");
        assertThat(admin.accessDenied()).isTrue();
    }

    @Test(groups = {"regression"})
    public void rulesAreReadOnlyForAnalysts() {
        loginAs(Role.FRAUD_ANALYST);
        AdminPage admin = new AdminPage(driver());
        admin.visit("/rules");
        assertThat(admin.rulesEditable()).isFalse();
    }

    @Test(groups = {"regression"})
    public void adminCreatesAUserAndSeesTheAuditEntry() {
        loginAs(Role.ADMIN);
        AdminPage admin = new AdminPage(driver());
        String username = TestData.unique("ui");
        admin.visit("/users");
        admin.createUser(username, "UI Created", "Ui-Created-Pass-1", "AUDITOR");
        admin.users().awaitRow(username);

        admin.visit("/audit");
        admin.filterAudit(username);
        assertThat(admin.audit().awaitRowCount(1).getFirst().getText()).contains("USER CREATED");
    }
}
