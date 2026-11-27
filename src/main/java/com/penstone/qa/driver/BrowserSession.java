package com.penstone.qa.driver;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.bidi.module.LogInspector;
import org.openqa.selenium.bidi.module.Network;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * One running browser plus what the framework records about it over WebDriver BiDi:
 * console messages, uncaught JavaScript errors, and requests the live-chat guard blocked.
 */
public final class BrowserSession implements AutoCloseable {

    private static final Logger LOG = LoggerFactory.getLogger(BrowserSession.class);

    private final WebDriver driver;
    private final BrowserSettings settings;
    private final List<ConsoleMessage> console = new CopyOnWriteArrayList<>();
    private final List<String> blockedRequests = new CopyOnWriteArrayList<>();
    private LogInspector logInspector;
    private Network network;

    BrowserSession(WebDriver driver, BrowserSettings settings) {
        this.driver = driver;
        this.settings = settings;
    }

    public WebDriver driver() {
        return driver;
    }

    public BrowserSettings settings() {
        return settings;
    }

    /** Console messages and JavaScript errors since the browser started. */
    public List<ConsoleMessage> console() {
        return List.copyOf(console);
    }

    /** URLs the live-chat guard refused to send. */
    public List<String> blockedRequests() {
        return List.copyOf(blockedRequests);
    }

    void attachLogInspector(LogInspector inspector) {
        this.logInspector = inspector;
        inspector.onConsoleEntry(e -> console.add(new ConsoleMessage(
                "console." + e.getMethod(), ConsoleMessage.Level.from(e.getLevel()), e.getText())));
        inspector.onJavaScriptException(e -> console.add(new ConsoleMessage(
                "exception", ConsoleMessage.Level.SEVERE, e.getText())));
    }

    void attachNetwork(Network network) {
        this.network = network;
    }

    void recordBlocked(String url) {
        blockedRequests.add(url);
        LOG.warn("Live-chat guard blocked a request to {}", url);
    }

    Network network() {
        return network;
    }

    @Override
    public void close() {
        closeQuietly(logInspector);
        closeQuietly(network);
        try {
            driver.quit();
        } catch (RuntimeException e) {
            LOG.warn("driver.quit() failed: {}", e.getMessage());
        }
    }

    private static void closeQuietly(AutoCloseable c) {
        if (c == null) {
            return;
        }
        try {
            c.close();
        } catch (Exception e) {
            LOG.debug("Closing {} failed: {}", c.getClass().getSimpleName(), e.getMessage());
        }
    }
}
