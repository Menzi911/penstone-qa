package com.penstone.qa.driver;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.penstone.qa.config.Config;
import com.penstone.qa.config.Viewport;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.bidi.module.LogInspector;
import org.openqa.selenium.bidi.module.Network;
import org.openqa.selenium.bidi.network.AddInterceptParameters;
import org.openqa.selenium.bidi.network.InterceptPhase;
import org.openqa.selenium.bidi.network.UrlPattern;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.chromium.ChromiumOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Starts browsers and keeps one per thread, so TestNG can run tests in parallel.
 * Drivers come from Selenium Manager (no WebDriverManager). No implicit waits are set: every wait is explicit.
 */
public final class DriverFactory {

    private static final Logger LOG = LoggerFactory.getLogger(DriverFactory.class);
    private static final ThreadLocal<BrowserSession> SESSION = new ThreadLocal<>();

    /** Path of the paid chat API. Requests to it are failed in the browser while the live guard is on. */
    public static final String LIVE_CHAT_PATH = "/api/penny";

    private static final String MOBILE_USER_AGENT = "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 "
            + "(KHTML, like Gecko) Chrome/130.0.0.0 Mobile Safari/537.36";

    private DriverFactory() {
    }

    public static BrowserSession start(BrowserSettings settings) {
        if (SESSION.get() != null) {
            quit();
        }
        LOG.info("Starting {} {} (headless={}, reducedMotion={}, liveChatBlocked={})", settings.browser(),
                settings.viewport(), settings.headless(), settings.reducedMotion(), settings.blockLiveChat());
        WebDriver driver = switch (settings.browser()) {
            case CHROME -> new ChromeDriver(chromium(new ChromeOptions(), settings));
            case EDGE -> new EdgeDriver(chromium(new EdgeOptions(), settings));
            case FIREFOX -> new FirefoxDriver(firefox(settings));
        };
        driver.manage().timeouts().pageLoadTimeout(Config.pageLoadTimeout());

        BrowserSession session = new BrowserSession(driver, settings);
        SESSION.set(session);
        session.attachLogInspector(new LogInspector(driver));
        if (settings.blockLiveChat()) {
            installLiveChatGuard(session);
        }
        return session;
    }

    public static WebDriver driver() {
        return session().driver();
    }

    public static BrowserSession session() {
        BrowserSession s = SESSION.get();
        if (s == null) {
            throw new IllegalStateException("No browser on this thread. Did BaseTest.setUp run?");
        }
        return s;
    }

    public static boolean hasSession() {
        return SESSION.get() != null;
    }

    public static void quit() {
        BrowserSession s = SESSION.get();
        SESSION.remove();
        if (s != null) {
            s.close();
        }
    }

    private static <T extends ChromiumOptions<T>> T chromium(T options, BrowserSettings s) {
        options.enableBiDi();
        Viewport vp = s.viewport();
        if (s.headless()) {
            options.addArguments("--headless=new");
        }
        options.addArguments(
                "--no-first-run",
                "--disable-search-engine-choice-screen",
                "--disable-notifications",
                "--lang=en-US");
        if (isCi()) {
            options.addArguments("--no-sandbox", "--disable-dev-shm-usage");
        }
        if (s.reducedMotion()) {
            options.addArguments("--force-prefers-reduced-motion");
        }
        if (vp.isMobile()) {
            // Desktop Chrome on Windows can't size a window below ~500px, so emulate the phone instead.
            options.setExperimentalOption("mobileEmulation", Map.of(
                    "deviceMetrics", Map.of("width", vp.width(), "height", vp.height(), "pixelRatio", 3.0,
                            "touch", true),
                    "userAgent", MOBILE_USER_AGENT));
            options.addArguments("--window-size=" + Math.max(vp.width(), 500) + "," + (vp.height() + 140));
        } else {
            options.addArguments("--window-size=" + vp.width() + "," + vp.height());
        }
        return options;
    }

    private static FirefoxOptions firefox(BrowserSettings s) {
        FirefoxOptions options = new FirefoxOptions();
        options.enableBiDi();
        if (s.headless()) {
            options.addArguments("-headless");
        }
        options.addArguments("--width=" + s.viewport().width(), "--height=" + s.viewport().height());
        options.addPreference("intl.accept_languages", "en-US");
        if (s.reducedMotion()) {
            options.addPreference("ui.prefersReducedMotion", 1);
        }
        return options;
    }

    /**
     * Fails any request to the paid chat API before it leaves the browser. This is a second lock behind the
     * rule that tests never send a chat message: if a test or a site change ever triggers one, it is blocked
     * and recorded on the session instead of costing money.
     */
    private static void installLiveChatGuard(BrowserSession session) {
        Network network = new Network(session.driver());
        session.attachNetwork(network);
        network.onBeforeRequestSent(event -> {
            String url = event.getRequest().getUrl();
            LOG.debug("BiDi beforeRequestSent blocked={} {}", event.isBlocked(), url);
            if (event.isBlocked() && url.contains(LIVE_CHAT_PATH)) {
                session.recordBlocked(url);
                String requestId = event.getRequest().getRequestId();
                // Sent from another thread so the BiDi event thread never blocks on a command's reply
                // (ChromeDriver can hold the reply while another WebDriver command, e.g. a script, is running)
                CompletableFuture.runAsync(() -> {
                    try {
                        network.failRequest(requestId);
                    } catch (RuntimeException e) {
                        LOG.warn("Could not fail blocked request {}: {}", url, e.getMessage());
                    }
                });
            }
        });
        network.addIntercept(new AddInterceptParameters(InterceptPhase.BEFORE_REQUEST_SENT)
                .urlPattern(new UrlPattern().pathname(LIVE_CHAT_PATH)));
    }

    private static boolean isCi() {
        return System.getenv("CI") != null;
    }
}
