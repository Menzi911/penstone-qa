package com.penstone.qa.pages;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.penstone.qa.components.ChatWidget;
import com.penstone.qa.components.ContactForm;
import com.penstone.qa.components.DayAtWork;
import com.penstone.qa.components.Faq;
import com.penstone.qa.components.Footer;
import com.penstone.qa.components.Header;
import com.penstone.qa.components.Hero;
import com.penstone.qa.components.HowItWorks;
import com.penstone.qa.components.Services;
import com.penstone.qa.components.Team;
import com.penstone.qa.config.Config;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

/** The whole one-page site, made of section components. */
public class HomePage extends BasePage {

    private final Header header;
    private final Hero hero;
    private final DayAtWork dayAtWork;
    private final Services services;
    private final HowItWorks howItWorks;
    private final Team team;
    private final Faq faq;
    private final ContactForm contactForm;
    private final ChatWidget chatWidget;
    private final Footer footer;

    public HomePage(WebDriver driver) {
        super(driver);
        this.header = new Header(driver);
        this.hero = new Hero(driver);
        this.dayAtWork = new DayAtWork(driver);
        this.services = new Services(driver);
        this.howItWorks = new HowItWorks(driver);
        this.team = new Team(driver);
        this.faq = new Faq(driver);
        this.contactForm = new ContactForm(driver);
        this.chatWidget = new ChatWidget(driver);
        this.footer = new Footer(driver);
    }

    @Step("Open the home page")
    public HomePage open() {
        driver.get(Config.baseUrl());
        waitUntilLoaded();
        return this;
    }

    public HomePage waitUntilLoaded() {
        waits.documentReady();
        waits.visible(By.tagName("h1"));
        return this;
    }

    /** The site's script reveals the floating Penny about 1.2 s after load; after that the page is settled. */
    public HomePage waitUntilSettled() {
        waits.until("the site's script to finish start-up (Penny revealed)",
                d -> d.findElement(By.cssSelector("[data-penny-float]")).getDomAttribute("hidden") == null);
        return this;
    }

    /** Main sections in page order, by name, as the smoke test checks them. */
    public Map<String, By> mainSections() {
        Map<String, By> sections = new LinkedHashMap<>();
        sections.put("Header", header.rootLocator());
        sections.put("Hero", hero.rootLocator());
        sections.put("A day at work", dayAtWork.rootLocator());
        sections.put("Services", services.rootLocator());
        sections.put("How it works", howItWorks.rootLocator());
        sections.put("Team", team.rootLocator());
        sections.put("FAQ", faq.rootLocator());
        sections.put("Contact", contactForm.rootLocator());
        sections.put("Footer", footer.rootLocator());
        return sections;
    }

    public WebElement section(String id) {
        return driver.findElement(By.id(id));
    }

    /** Waits until an in-page link has brought this section into place. */
    @Step("Wait for #{id} to be scrolled into place")
    public WebElement waitForSectionInPlace(String id) {
        WebElement section = section(id);
        waits.scrollSettled();
        waits.scrolledTo(section);
        return section;
    }

    public String locationHash() {
        return String.valueOf(ui.js("return location.hash;"));
    }

    /** Top of the section's first heading relative to the viewport. */
    public double headingTop(String sectionId) {
        return ((Number) ui.js("return arguments[0].querySelector('h1, h2').getBoundingClientRect().top;",
                section(sectionId))).doubleValue();
    }

    /** Every visible link that points at the contact form. */
    public List<WebElement> visibleContactLinks() {
        return driver.findElements(By.cssSelector("a[href='#contact']")).stream()
                .filter(WebElement::isDisplayed)
                .toList();
    }

    public List<WebElement> allLinks() {
        return driver.findElements(By.cssSelector("a[href]"));
    }

    public List<WebElement> whatsappLinks() {
        return driver.findElements(By.cssSelector("a[href*='wa.me/']"));
    }

    /** Absolute URLs of every link, image, script, stylesheet and icon on the page (resolved by the browser). */
    @SuppressWarnings("unchecked")
    public List<String> resourceUrls() {
        return (List<String>) ui.js("""
                const urls = new Set();
                document.querySelectorAll('a[href]').forEach(a => urls.add(a.href));
                document.querySelectorAll('img[src]').forEach(i => urls.add(i.src));
                document.querySelectorAll('source[srcset]').forEach(s =>
                    s.srcset.split(',').forEach(part => urls.add(new URL(part.trim().split(' ')[0], document.baseURI).href)));
                document.querySelectorAll('script[src]').forEach(s => urls.add(s.src));
                document.querySelectorAll('link[rel~="stylesheet"][href], link[rel~="icon"][href]').forEach(l => urls.add(l.href));
                return [...urls].filter(u => u.startsWith('http'));
                """);
    }

    /** hrefs of in-page links, e.g. "#day". */
    public List<String> anchorHrefs() {
        return driver.findElements(By.cssSelector("a[href^='#']")).stream()
                .map(a -> a.getDomAttribute("href")).distinct().toList();
    }

    /** Images whose file loaded but decoded to nothing (naturalWidth 0). */
    @SuppressWarnings("unchecked")
    public List<String> brokenImages() {
        return (List<String>) ui.js("""
                return [...document.images]
                    .filter(i => i.complete && i.getAttribute('src') && i.naturalWidth === 0)
                    .map(i => i.currentSrc || i.src);
                """);
    }

    public Header header() {
        return header;
    }

    public Hero hero() {
        return hero;
    }

    public DayAtWork dayAtWork() {
        return dayAtWork;
    }

    public Services services() {
        return services;
    }

    public HowItWorks howItWorks() {
        return howItWorks;
    }

    public Team team() {
        return team;
    }

    public Faq faq() {
        return faq;
    }

    public ContactForm contactForm() {
        return contactForm;
    }

    public ChatWidget chatWidget() {
        return chatWidget;
    }

    public Footer footer() {
        return footer;
    }
}
