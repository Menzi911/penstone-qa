package com.penstone.qa.listeners;

import java.util.Arrays;
import java.util.concurrent.atomic.AtomicInteger;

import com.penstone.qa.base.Groups;
import com.penstone.qa.config.Config;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.IRetryAnalyzer;
import org.testng.ITestResult;

/**
 * Retries a failed test once (retryCount=1, the brief's maximum). Live tests are never retried, because a
 * retry would send a second form or a second paid chat message.
 */
public class RetryAnalyzer implements IRetryAnalyzer {

    private static final Logger LOG = LoggerFactory.getLogger(RetryAnalyzer.class);
    private final AtomicInteger attempts = new AtomicInteger();

    @Override
    public boolean retry(ITestResult result) {
        boolean live = Arrays.stream(result.getMethod().getGroups()).anyMatch(Groups.LIVE::contains);
        if (live || attempts.get() >= Config.retryCount()) {
            return false;
        }
        attempts.incrementAndGet();
        LOG.warn("[RETRY] {} failed ({}), retrying", TestListener.name(result),
                result.getThrowable() == null ? "no exception" : result.getThrowable().getClass().getSimpleName());
        return true;
    }
}
