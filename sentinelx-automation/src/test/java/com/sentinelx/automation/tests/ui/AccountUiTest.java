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

public class AccountUiTest extends BaseUiTest {

    @Test(groups = {"smoke", "regression"})
    public void analystCreatesFreezesAndUnfreezesAnAccount() {
        loginAs(Role.FRAUD_ANALYST);
        String holder = TestData.unique("UI Holder");
        AccountDetailPage detail = new AccountsPage(driver()).open().create(holder, "2500");
        assertThat(detail.number()).matches("SX\\d{10}");
        assertThat(detail.status()).isEqualTo("ACTIVE");

        detail.freeze("Card reported stolen");
        toast().await("success", "Account frozen");
        detail.unfreeze("Card replaced");
        assertThat(detail.status()).isEqualTo("ACTIVE");
    }

    @Test(groups = {"regression", "negative"})
    public void auditorCannotChangeAccountStatus() {
        String number = new AccountClient(Role.FRAUD_ANALYST).newAccount(100);
        loginAs(Role.AUDITOR);
        assertThat(new AccountDetailPage(driver()).open(number).canChangeStatus()).isFalse();
    }
}
