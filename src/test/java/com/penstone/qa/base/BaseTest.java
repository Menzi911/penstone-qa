package com.penstone.qa.base;

import java.lang.reflect.Method;
import java.util.Arrays;

import com.penstone.qa.config.Config;
import com.penstone.qa.data.SiteContent;
import com.penstone.qa.driver.BrowserSession;
import com.penstone.qa.driver.BrowserSettings;
import com.penstone.qa.driver.DriverFactory;
import com.penstone.qa.pages.HomePage;
import org.openqa.selenium.WebDriver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.ITestContext;
import org.testng.SkipException;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

/**
 * Every test gets its own browser, started by {@link #openHome()} inside the test (so a browser or site that
 * won't start fails the test rather than silently skipping it) and closed after the test.
 * Browser and viewport can be set per {@code <test>} block in the suite XML.
 */
public abstract class BaseTest {

    protected static final Logger LOG = LoggerFactory.getLogger(BaseTest.class);
    protected static final SiteContent CONTENT = SiteContent.get();

    private static final ThreadLocal<BrowserSettings> SETTINGS = new ThreadLocal<>();
    private static final ThreadLocal<HomePage> HOME = new ThreadLocal<>();

    @BeforeMethod(alwaysRun = true)
    public void prepare(Method method, ITestContext context) {
        Test test = method.getAnnotation(Test.class);
        boolean live = test != null && Arrays.stream(test.groups()).anyMatch(Groups.LIVE::contains);
        if (live && !Config.allowLive()) {
            throw new SkipException("Live test skipped: it completes the form or calls the paid chat API. "
                    + "Run with -Plive (or -DallowLive=true) to enable it.");
        }
        String browser = context.getCurrentXmlTest().getParameter("browser");
        String viewport = context.getCurrentXmlTest().getParameter("viewport");
        SETTINGS.set(BrowserSettings.from(browser, viewport));
    }

    @AfterMethod(alwaysRun = true)
    public void tearDown() {
        HOME.remove();
        DriverFactory.quit();
    }

    /** Starts this test's browser and opens the home page. */
    protected HomePage openHome() {
        BrowserSession session = DriverFactory.start(settings());
        HomePage page = new HomePage(session.driver()).open();
        HOME.set(page);
        return page;
    }

    protected HomePage home() {
        HomePage page = HOME.get();
        if (page == null) {
            throw new IllegalStateException("Call openHome() first");
        }
        return page;
    }

    protected WebDriver driver() {
        return DriverFactory.driver();
    }

    protected BrowserSession session() {
        return DriverFactory.session();
    }

    protected BrowserSettings settings() {
        BrowserSettings s = SETTINGS.get();
        return s != null ? s : BrowserSettings.from(null, null);
    }
}
