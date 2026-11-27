package com.penstone.qa.components;

import java.util.List;

import com.penstone.qa.config.Config;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

/**
 * Penny, the AI chat ({@code [data-penny-float]}). The panel {@code #penny} opens from four buttons, all
 * {@code aria-controls="penny"}. Every message, including a tap on a suggestion chip, is a paid call to
 * {@code /api/penny}, so this class exposes no way to click a chip and only sends text with the live
 * guard off.
 */
public class ChatWidget extends BaseComponent {

    /** Every button that opens the panel. */
    public enum EntryPoint {
        LAUNCHER("floating 'Ask Penny' button", By.cssSelector("button[data-penny-launch]")),
        HERO("hero 'Chat with Penny'", By.cssSelector("#top button[data-penny-toggle]")),
        FAQ("FAQ 'Ask Penny your question'", By.cssSelector("#faq button[data-penny-toggle]")),
        CONTACT("contact 'Or ask Penny'", By.cssSelector("#contact button[data-penny-toggle]"));

        private final String description;
        private final By locator;

        EntryPoint(String description, By locator) {
            this.description = description;
            this.locator = locator;
        }

        public By locator() {
            return locator;
        }

        @Override
        public String toString() {
            return description;
        }
    }

    private static final By PANEL = By.id("penny");
    private static final By CLOSE = By.cssSelector("button[data-penny-close]");
    private static final By INPUT = By.id("penny-input");
    private static final By SEND = By.cssSelector("form[data-penny-form] button[type='submit']");
    private static final By CHIPS = By.cssSelector("[data-penny-chips] button");
    private static final By LOG_ROWS = By.cssSelector("[data-penny-log] > *");
    private static final By GREETING = By.cssSelector("[data-penny-greet] .penny__text");
    private static final By OPENERS = By.cssSelector("[aria-controls='penny']");

    public ChatWidget(WebDriver driver) {
        super(driver, By.cssSelector("[data-penny-float]"));
    }

    public WebElement entryPoint(EntryPoint entry) {
        return waits.present(driver, entry.locator());
    }

    public WebElement panel() {
        return driver.findElement(PANEL);
    }

    public boolean isOpen() {
        WebElement p = panel();
        return p.getDomAttribute("hidden") == null && p.isDisplayed();
    }

    /** aria-expanded of every opener. The site keeps them all in step. */
    public List<String> openersExpanded() {
        return driver.findElements(OPENERS).stream().map(b -> b.getDomAttribute("aria-expanded")).toList();
    }

    @Step("Open Penny from the {entry}")
    public void openFrom(EntryPoint entry) {
        WebElement button = showEntryPoint(entry);
        ui.click(button);
        waitOpen();
    }

    /**
     * Presses an opener again while the panel is open; it toggles the panel shut. The keyboard is used
     * because the open panel can sit on top of the button.
     */
    @Step("Toggle Penny with the {entry}")
    public void toggleWith(EntryPoint entry) {
        WebElement button = entryPoint(entry);
        if (entry != EntryPoint.LAUNCHER) {
            ui.scrollToCenter(button);
        }
        button.sendKeys(Keys.ENTER);
    }

    /**
     * Makes an opener visible and returns it. The floating launcher is hidden while the hero is on screen
     * (the hero has its own Penny button) and while the contact section is, so for it the page is scrolled
     * to the Services section first.
     */
    public WebElement showEntryPoint(EntryPoint entry) {
        WebElement button = entryPoint(entry);
        if (entry == EntryPoint.LAUNCHER) {
            ui.js("document.getElementById('services').scrollIntoView({block: 'start', behavior: 'instant'});");
        } else {
            ui.scrollToCenter(button);
        }
        return waits.clickable(button);
    }

    @Step("Close Penny with the close button")
    public void close() {
        ui.click(find(CLOSE));
        waitClosed();
    }

    @Step("Close Penny with Escape")
    public void closeWithEscape() {
        ui.pressEscape();
        waitClosed();
    }

    public void waitOpen() {
        waits.until("Penny panel to open", d -> isOpen());
    }

    public void waitClosed() {
        waits.until("Penny panel to close", d -> !isOpen());
    }

    public WebElement closeButton() {
        return find(CLOSE);
    }

    public WebElement input() {
        return find(INPUT);
    }

    public WebElement sendButton() {
        return find(SEND);
    }

    public int chipCount() {
        return findAll(CHIPS).size();
    }

    public List<String> chipTexts() {
        return findAll(CHIPS).stream().map(BaseComponent::text).toList();
    }

    public String greeting() {
        return text(find(GREETING));
    }

    public String panelLabel() {
        return panel().getDomAttribute("aria-label");
    }

    public int logRowCount() {
        return findAll(LOG_ROWS).size();
    }

    public String focusedElementLabel() {
        return String.valueOf(ui.js("const a = document.activeElement; return a ? (a.getDomAttribute('aria-label') || a.id || a.tagName) : '';"));
    }

    /** Presses Send with an empty box: the site's script refuses to send. Safe, no request is made. */
    @Step("Press Send with an empty message")
    public void pressSendEmpty() {
        WebElement in = input();
        in.clear();
        ui.click(sendButton());
    }

    /** Sends a real message to the paid AI. Refuses unless the live guard is off ({@code -DallowLive=true}). */
    @Step("Send '{message}' to Penny (live)")
    public void sendLiveMessage(String message) {
        if (!Config.allowLive()) {
            throw new IllegalStateException("Sending a chat message is only allowed with -DallowLive=true");
        }
        ui.type(input(), message);
        ui.click(sendButton());
    }
}
