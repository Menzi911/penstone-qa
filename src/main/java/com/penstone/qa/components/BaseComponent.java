package com.penstone.qa.components;

import java.util.List;

import com.penstone.qa.utils.Ui;
import com.penstone.qa.utils.Waits;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

/** A section of the one-page site, found from a root locator. */
public abstract class BaseComponent {

    protected final WebDriver driver;
    protected final Waits waits;
    protected final Ui ui;
    private final By rootLocator;

    protected BaseComponent(WebDriver driver, By rootLocator) {
        this.driver = driver;
        this.rootLocator = rootLocator;
        this.waits = new Waits(driver);
        this.ui = new Ui(driver, waits);
    }

    public Waits waits() {
        return waits;
    }

    public Ui ui() {
        return ui;
    }

    public By rootLocator() {
        return rootLocator;
    }

    public WebElement root() {
        return waits.present(driver, rootLocator);
    }

    public boolean isDisplayed() {
        List<WebElement> found = driver.findElements(rootLocator);
        return !found.isEmpty() && found.get(0).isDisplayed();
    }

    public void scrollIntoView() {
        ui.scrollToCenter(root());
    }

    protected WebElement find(By locator) {
        return waits.present(root(), locator);
    }

    protected List<WebElement> findAll(By locator) {
        return root().findElements(locator);
    }

    /** Text from the DOM, whether or not an animation has made it visible yet. */
    protected static String text(WebElement element) {
        String t = element.getDomProperty("textContent");
        return t == null ? "" : t.replaceAll("\\s+", " ").trim();
    }

    protected static boolean isTrue(WebElement element, String attribute) {
        return "true".equals(element.getDomAttribute(attribute));
    }
}
