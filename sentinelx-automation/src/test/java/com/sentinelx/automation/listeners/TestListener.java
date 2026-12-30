package com.sentinelx.automation.listeners;

import com.sentinelx.automation.driver.DriverManager;
import com.sentinelx.automation.utils.Diagnostics;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.*;

public class TestListener implements ITestListener, ISuiteListener, IInvokedMethodListener {
    private static final Logger LOG = LoggerFactory.getLogger(TestListener.class);

    @Override
    public void onStart(ISuite suite) {
        Diagnostics.writeReportMetadata(suite.getName());
    }

    @Override
    public void onTestStart(ITestResult result) {
        LOG.info("START  {}", name(result));
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        LOG.info("PASS   {} ({} ms)", name(result), result.getEndMillis() - result.getStartMillis());
    }

    @Override
    public void onTestFailure(ITestResult result) {
        LOG.error("FAIL   {}", name(result), result.getThrowable());
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        LOG.warn("SKIP   {}", name(result));
    }

    /** Runs before @AfterMethod closes the browser, so the screenshot shows the failure. */
    @Override
    public void afterInvocation(IInvokedMethod method, ITestResult result) {
        if (method.isTestMethod() && result.getStatus() == ITestResult.FAILURE && DriverManager.get() != null) {
            Diagnostics.captureScreenshot(name(result));
        }
    }

    private static String name(ITestResult result) {
        return result.getTestClass().getRealClass().getSimpleName() + "." + result.getName();
    }
}
