package com.penstone.qa.listeners;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Properties;
import java.util.stream.Collectors;

import com.penstone.qa.config.Config;
import com.penstone.qa.driver.BrowserSession;
import com.penstone.qa.driver.DriverFactory;
import io.qameta.allure.Allure;
import io.qameta.allure.AttachmentOptions;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.IInvokedMethod;
import org.testng.IInvokedMethodListener;
import org.testng.ISuite;
import org.testng.ISuiteListener;
import org.testng.ITestListener;
import org.testng.ITestResult;
import org.testng.SkipException;

/**
 * Logs every result and, when a test fails, attaches evidence to Allure: a screenshot, the page source, the
 * URL, and the browser console (plus any requests the live-chat guard blocked). Screenshots are also saved
 * to {@code target/screenshots} for CI artifacts.
 *
 * <p>Evidence is captured in {@code afterInvocation}, which runs right after the test method and before
 * {@code @AfterMethod} closes the browser, and while Allure still has the test case open.
 */
public class TestListener implements ITestListener, IInvokedMethodListener, ISuiteListener {

    private static final Logger LOG = LoggerFactory.getLogger(TestListener.class);
    private static final Path SCREENSHOTS = Paths.get("target", "screenshots");

    @Override
    public void onStart(ISuite suite) {
        LOG.info("Suite '{}' against {} on {} ({}; headless={})", suite.getName(), Config.baseUrl(),
                Config.browser(), Config.viewport(), Config.headless());
        writeAllureEnvironment(suite);
    }

    @Override
    public void afterInvocation(IInvokedMethod method, ITestResult result) {
        if (!method.isTestMethod() || result.getThrowable() == null
                || result.getThrowable() instanceof SkipException || !DriverFactory.hasSession()) {
            return;
        }
        BrowserSession session = DriverFactory.session();
        attachScreenshot(session, result);
        attachText("Page URL", safe(() -> session.driver().getCurrentUrl()));
        attachText("Browser console", consoleReport(session));
        Allure.attachment("Page source", "text/html", safe(() -> session.driver().getPageSource()), AttachmentOptions.withFileExtension("html"));
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        LOG.info("[PASS] {} ({} ms)", name(result), duration(result));
    }

    @Override
    public void onTestFailure(ITestResult result) {
        LOG.error("[FAIL] {} ({} ms): {}", name(result), duration(result), message(result));
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        if (result.wasRetried()) {
            LOG.warn("[RETRIED] {}: {}", name(result), message(result));
        } else {
            LOG.info("[SKIP] {}: {}", name(result), message(result));
        }
    }

    static String name(ITestResult result) {
        String base = "[" + result.getTestContext().getName() + "] "
                + result.getTestClass().getRealClass().getSimpleName() + "." + result.getMethod().getMethodName();
        Object[] params = result.getParameters();
        if (params == null || params.length == 0) {
            return base;
        }
        return base + Arrays.stream(params).map(String::valueOf).collect(Collectors.joining(", ", "(", ")"));
    }

    private static void attachScreenshot(BrowserSession session, ITestResult result) {
        try {
            byte[] png = ((TakesScreenshot) session.driver()).getScreenshotAs(OutputType.BYTES);
            Allure.attachment("Screenshot", "image/png", new ByteArrayInputStream(png), AttachmentOptions.withFileExtension("png"));
            Files.createDirectories(SCREENSHOTS);
            String file = name(result).replaceAll("[^A-Za-z0-9._-]+", "_") + "_" + System.currentTimeMillis() + ".png";
            Files.write(SCREENSHOTS.resolve(file), png);
        } catch (IOException | RuntimeException e) {
            LOG.warn("Could not take a screenshot: {}", e.getMessage());
        }
    }

    private static String consoleReport(BrowserSession session) {
        StringBuilder sb = new StringBuilder();
        session.console().forEach(m -> sb.append(m).append('\n'));
        if (sb.isEmpty()) {
            sb.append("(no console messages)\n");
        }
        if (!session.blockedRequests().isEmpty()) {
            sb.append("\nBlocked by the live-chat guard:\n");
            session.blockedRequests().forEach(u -> sb.append(u).append('\n'));
        }
        return sb.toString();
    }

    private static void attachText(String name, String text) {
        Allure.attachment(name, "text/plain", text, AttachmentOptions.withFileExtension("txt"));
    }

    private static void writeAllureEnvironment(ISuite suite) {
        Path dir = Paths.get(System.getProperty("allure.results.directory", "target/allure-results"));
        Properties env = new Properties();
        env.setProperty("Base URL", Config.baseUrl());
        env.setProperty("Browser", Config.browser());
        env.setProperty("Viewport", Config.viewport());
        env.setProperty("Headless", String.valueOf(Config.headless()));
        env.setProperty("Reduced motion", String.valueOf(Config.reducedMotion()));
        env.setProperty("Suite", suite.getName());
        env.setProperty("Java", System.getProperty("java.version"));
        env.setProperty("OS", System.getProperty("os.name"));
        try {
            Files.createDirectories(dir);
            try (OutputStream out = Files.newOutputStream(dir.resolve("environment.properties"))) {
                env.store(new java.io.OutputStreamWriter(out, StandardCharsets.UTF_8), null);
            }
        } catch (IOException e) {
            LOG.warn("Could not write Allure environment: {}", e.getMessage());
        }
    }

    private static long duration(ITestResult r) {
        return r.getEndMillis() - r.getStartMillis();
    }

    private static String message(ITestResult r) {
        Throwable t = r.getThrowable();
        if (t == null) {
            return "";
        }
        String m = String.valueOf(t.getMessage());
        return m.length() > 300 ? m.substring(0, 300) + "..." : m;
    }

    private interface Supplier {
        String get();
    }

    private static String safe(Supplier s) {
        try {
            return s.get();
        } catch (RuntimeException e) {
            return "(unavailable: " + e.getMessage() + ")";
        }
    }
}
