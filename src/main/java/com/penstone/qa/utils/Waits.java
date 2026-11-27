package com.penstone.qa.utils;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

import com.penstone.qa.config.Config;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.SearchContext;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

/** Explicit waits. The framework never uses implicit waits or Thread.sleep. */
public final class Waits {

    private static final Duration POLL = Duration.ofMillis(100);

    private final WebDriver driver;
    private final Duration timeout;

    public Waits(WebDriver driver) {
        this(driver, Config.timeout());
    }

    public Waits(WebDriver driver, Duration timeout) {
        this.driver = driver;
        this.timeout = timeout;
    }

    /** Waits for a condition, failing with {@code description} if it doesn't come true in time. */
    public <T> T until(String description, Function<WebDriver, T> condition) {
        WebDriverWait wait = new WebDriverWait(driver, timeout, POLL);
        wait.withMessage(description);
        wait.ignoring(StaleElementReferenceException.class);
        wait.ignoring(NoSuchElementException.class);
        return wait.until(condition);
    }

    public WebElement visible(By locator) {
        return until("element visible: " + locator, ExpectedConditions.visibilityOfElementLocated(locator));
    }

    public WebElement visible(WebElement element) {
        return until("element visible: " + element, ExpectedConditions.visibilityOf(element));
    }

    public WebElement present(SearchContext root, By locator) {
        return until("element present: " + locator, d -> root.findElement(locator));
    }

    public List<WebElement> atLeast(SearchContext root, By locator, int count) {
        return until(count + "+ elements: " + locator, d -> {
            List<WebElement> found = root.findElements(locator);
            return found.size() >= count ? found : null;
        });
    }

    public WebElement clickable(WebElement element) {
        return until("element clickable: " + element, ExpectedConditions.elementToBeClickable(element));
    }

    public boolean invisible(WebElement element) {
        return until("element hidden: " + element, ExpectedConditions.invisibilityOf(element));
    }

    public boolean attributeIs(WebElement element, String attribute, String value) {
        return until(attribute + "='" + value + "' on " + element,
                d -> value.equals(element.getDomAttribute(attribute)));
    }

    public boolean textIs(WebElement element, String text) {
        return until("text '" + text + "' in " + element, d -> text.equals(element.getText().trim()));
    }

    public void documentReady() {
        until("document.readyState == complete",
                d -> "complete".equals(((JavascriptExecutor) d).executeScript("return document.readyState")));
    }

    /**
     * The element is where an in-page link puts it: its top at its scroll-margin, or, for a section near
     * the end of the page that can't scroll that far, fully reachable at the bottom of the page.
     */
    public void scrolledTo(WebElement element) {
        until("scrolled to " + describe(element), d -> (Boolean) ((JavascriptExecutor) d).executeScript("""
                const el = arguments[0];
                const r = el.getBoundingClientRect();
                const margin = parseFloat(getComputedStyle(el).scrollMarginTop) || 0;
                const doc = document.documentElement;
                const atBottom = Math.ceil(window.scrollY + window.innerHeight) >= doc.scrollHeight - 2;
                return Math.abs(r.top - margin) <= 4 || (atBottom && r.top >= -1 && r.top < window.innerHeight);
                """, element));
    }

    /** Scroll position has stopped changing (smooth scrolling, if any, has finished). */
    public void scrollSettled() {
        AtomicReference<Object> last = new AtomicReference<>();
        until("scroll position to settle", d -> {
            Object now = ((JavascriptExecutor) d).executeScript("return Math.round(window.scrollY)");
            boolean same = now.equals(last.get());
            last.set(now);
            return same;
        });
    }

    private static String describe(WebElement element) {
        try {
            String id = element.getDomAttribute("id");
            return element.getTagName() + (id == null || id.isEmpty() ? "" : "#" + id);
        } catch (RuntimeException e) {
            return element.toString();
        }
    }
}
