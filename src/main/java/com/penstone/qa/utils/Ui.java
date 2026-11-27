package com.penstone.qa.utils;

import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;

/** Small set of user actions, each built on explicit waits. */
public final class Ui {

    private final WebDriver driver;
    private final Waits waits;

    public Ui(WebDriver driver, Waits waits) {
        this.driver = driver;
        this.waits = waits;
    }

    /**
     * Real click: scroll the element to the middle of the screen first, clear of the sticky header and
     * the floating chat button, then wait until it can be clicked.
     */
    public void click(WebElement element) {
        scrollToCenter(element);
        waits.clickable(element).click();
    }

    public void type(WebElement element, String text) {
        scrollToCenter(element);
        waits.visible(element);
        element.clear();
        element.sendKeys(text);
    }

    /**
     * Scrolls the element to the middle of the screen. Elements inside a fixed container (the header,
     * Penny's launcher) are already on screen and are left alone: scrolling for them would only move the
     * page underneath, and the site's header fades out when the page scrolls down.
     */
    public void scrollToCenter(WebElement element) {
        js("""
                const el = arguments[0];
                for (let n = el; n && n !== document.body; n = n.parentElement) {
                    if (getComputedStyle(n).position === 'fixed') return;
                }
                el.scrollIntoView({block: 'center', inline: 'nearest', behavior: 'instant'});
                """, element);
    }

    /**
     * Waits until the browser has rendered two more frames. The site reacts to scrolling in a
     * requestAnimationFrame handler, so this is the explicit "it has seen the scroll" signal.
     */
    public void waitForFrames() {
        ((JavascriptExecutor) driver).executeAsyncScript(
                "const done = arguments[arguments.length - 1];"
                        + "requestAnimationFrame(() => requestAnimationFrame(() => done(true)));");
    }

    public void scrollToTop() {
        js("window.scrollTo({top: 0, behavior: 'instant'});");
    }

    public long scrollY() {
        return ((Number) js("return Math.round(window.scrollY);")).longValue();
    }

    public void pressEscape() {
        new Actions(driver).sendKeys(Keys.ESCAPE).perform();
    }

    public Object js(String script, Object... args) {
        return ((JavascriptExecutor) driver).executeScript(script, args);
    }
}
