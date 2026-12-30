package com.sentinelx.automation.listeners;

import com.sentinelx.automation.config.Config;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.remote.UnreachableBrowserException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.IRetryAnalyzer;
import org.testng.ITestResult;

/** Retries infrastructure hiccups only. Assertion failures are defects and are never retried. */
public class RetryAnalyzer implements IRetryAnalyzer {
    private static final Logger LOG = LoggerFactory.getLogger(RetryAnalyzer.class);
    private int attempts;

    @Override
    public boolean retry(ITestResult result) {
        if (attempts >= Config.retryCount() || !isTransient(result.getThrowable())) return false;
        attempts++;
        LOG.warn("Retrying {} after transient failure: {}", result.getName(), result.getThrowable().toString());
        return true;
    }

    static boolean isTransient(Throwable error) {
        for (Throwable t = error; t != null; t = t.getCause()) {
            if (t instanceof java.net.SocketException || t instanceof java.net.SocketTimeoutException
                    || t instanceof UnreachableBrowserException || t instanceof StaleElementReferenceException) {
                return true;
            }
        }
        return false;
    }
}
