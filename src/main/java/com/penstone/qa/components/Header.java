package com.penstone.qa.components;

import java.util.List;

import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

/**
 * Fixed site header. At 1000px and wider it shows the links; below that, a menu button that opens a
 * full-screen menu ({@code #menu}, inert while closed).
 */
public class Header extends BaseComponent {

    private static final By LOGO = By.cssSelector("a[aria-label='Penstone, back to top']");
    private static final By NAV_LINKS = By.cssSelector("nav[data-nav-links] a");
    private static final By CTA = By.cssSelector("a[data-nav-cta]");
    private static final By MENU_TOGGLE = By.cssSelector("button[data-menu-toggle]");
    private static final By MENU_LABEL = By.cssSelector("[data-menu-label]");
    private static final By MENU = By.cssSelector("#menu[data-menu]");
    private static final By MENU_LINKS = By.cssSelector("#menu nav li a");
    private static final By MENU_CTA = By.cssSelector("#menu a[href='#contact']");

    public Header(WebDriver driver) {
        super(driver, By.cssSelector("header[data-nav]"));
    }

    public WebElement logo() {
        return find(LOGO);
    }

    public WebElement cta() {
        return find(CTA);
    }

    public List<String> navLinkTexts() {
        return findAll(NAV_LINKS).stream().map(BaseComponent::text).toList();
    }

    public List<String> navLinkHrefs() {
        return findAll(NAV_LINKS).stream().map(a -> a.getDomAttribute("href")).toList();
    }

    public boolean linksVisible() {
        List<WebElement> links = findAll(NAV_LINKS);
        return !links.isEmpty() && links.stream().allMatch(WebElement::isDisplayed);
    }

    public double height() {
        return ((Number) ui.js("return arguments[0].getBoundingClientRect().height;", root())).doubleValue();
    }

    /** Uses the header links on wide screens and the menu on narrow ones, as a visitor would. */
    @Step("Go to '{linkText}' from the header")
    public void goTo(String linkText) {
        reveal();
        if (usesMenu()) {
            openMenu();
            ui.click(menuLink(linkText));
        } else {
            ui.click(link(NAV_LINKS, linkText));
        }
    }

    @Step("Click the header logo")
    public void clickLogo() {
        reveal();
        ui.click(logo());
    }

    /**
     * The desktop CTA only shows once the hero's own CTA has scrolled away (and hides again at the form),
     * so this scrolls to the Services section first. On phones the CTA is in the menu.
     */
    @Step("Click the header CTA")
    public void clickCta() {
        if (usesMenu()) {
            reveal();
            openMenu();
            ui.click(find(MENU_CTA));
        } else {
            if (!isCtaShown()) {
                ui.js("document.getElementById('services').scrollIntoView({block: 'start', behavior: 'instant'});");
            }
            reveal();
            waits.until("header CTA to show", d -> isCtaShown());
            ui.click(cta());
        }
    }

    /** The site's own state for the CTA (independent of the whole header fading out on scroll). */
    public boolean isCtaShown() {
        WebElement cta = cta();
        String cls = cta.getDomAttribute("class");
        return cls != null && cls.contains("is-shown") && !"-1".equals(cta.getDomAttribute("tabindex"));
    }

    /** The header fades out while scrolling down. */
    public boolean isHidden() {
        String cls = root().getDomAttribute("class");
        return cls != null && cls.contains("is-hidden");
    }

    /** Brings a faded-out header back the way a visitor does: by scrolling up a little. */
    public void reveal() {
        waits.scrollSettled();
        ui.waitForFrames(); // let the site's scroll handler catch up before reading its state
        if (isHidden()) {
            ui.js("window.scrollBy({top: -200, behavior: 'instant'});");
            ui.waitForFrames();
            waits.until("header to reappear", d -> !isHidden());
        }
    }

    // ---- Mobile menu ----

    public boolean usesMenu() {
        return find(MENU_TOGGLE).isDisplayed();
    }

    public WebElement menuToggle() {
        return find(MENU_TOGGLE);
    }

    public WebElement menu() {
        return driver.findElement(MENU);
    }

    public String menuToggleLabel() {
        return text(find(MENU_LABEL));
    }

    public boolean isMenuOpen() {
        return isTrue(menuToggle(), "aria-expanded");
    }

    public boolean isMenuInert() {
        return Boolean.TRUE.equals(ui.js("return arguments[0].inert;", menu()));
    }

    public List<String> menuLinkTexts() {
        return driver.findElements(MENU_LINKS).stream().map(BaseComponent::text).toList();
    }

    @Step("Open the menu")
    public void openMenu() {
        if (!isMenuOpen()) {
            ui.click(menuToggle());
            waits.attributeIs(menuToggle(), "aria-expanded", "true");
            waits.visible(MENU_LINKS);
        }
    }

    @Step("Close the menu with its button")
    public void closeMenu() {
        if (isMenuOpen()) {
            ui.click(menuToggle());
            waits.attributeIs(menuToggle(), "aria-expanded", "false");
        }
    }

    public WebElement menuCta() {
        return driver.findElement(MENU_CTA);
    }

    public WebElement menuLink(String text) {
        return link(MENU_LINKS, text);
    }

    private WebElement link(By locator, String text) {
        return driver.findElements(locator).stream()
                .filter(a -> text(a).equals(text))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No link '" + text + "' in " + locator));
    }
}
