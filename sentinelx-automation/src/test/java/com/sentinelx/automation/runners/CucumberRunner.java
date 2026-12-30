package com.sentinelx.automation.runners;

import com.sentinelx.automation.utils.Diagnostics;
import io.cucumber.testng.AbstractTestNGCucumberTests;
import io.cucumber.testng.CucumberOptions;
import org.testng.annotations.BeforeSuite;
import org.testng.annotations.DataProvider;

/** Scenarios run in parallel. Tags are chosen with -Dtags=... (cucumber.filter.tags). */
@CucumberOptions(
        features = "classpath:features",
        glue = "com.sentinelx.automation.stepdefinitions",
        plugin = {"summary", "html:target/cucumber-report.html", "io.qameta.allure.cucumber7jvm.AllureCucumber7Jvm"})
public class CucumberRunner extends AbstractTestNGCucumberTests {

    @BeforeSuite(alwaysRun = true)
    public void reportMetadata() {
        Diagnostics.writeReportMetadata("Cucumber");
    }

    @Override
    @DataProvider(parallel = true)
    public Object[][] scenarios() {
        return super.scenarios();
    }
}
