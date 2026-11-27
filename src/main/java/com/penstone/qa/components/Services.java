package com.penstone.qa.components;

import java.util.List;

import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

/**
 * {@code section#services}: an index of three service parts ({@code #find}, {@code #answer}, {@code #care}),
 * each with a heading and a checklist, and the "Everything we can set up" list ({@code #all}) of six
 * expandable rows.
 */
public class Services extends BaseComponent {

    private static final By INDEX_LINKS = By.cssSelector("a[data-svc-link]");
    private static final By PARTS = By.cssSelector("article[data-svc]");
    private static final By CATALOGUE_ROWS = By.cssSelector("#all details");

    public record Part(String id, String heading, List<String> bullets, String note) {
    }

    public record Row(String name, String summary, List<String> bullets) {
    }

    public Services(WebDriver driver) {
        super(driver, By.id("services"));
    }

    public List<String> indexLinkTexts() {
        return findAll(INDEX_LINKS).stream().map(BaseComponent::text).toList();
    }

    public List<String> indexLinkTargets() {
        return findAll(INDEX_LINKS).stream().map(a -> a.getDomAttribute("href")).toList();
    }

    @Step("Click service index link '{text}'")
    public WebElement clickIndexLink(String text) {
        WebElement link = findAll(INDEX_LINKS).stream().filter(a -> text(a).equals(text)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No service index link '" + text + "'"));
        String targetId = link.getDomAttribute("href").substring(1);
        ui.click(link);
        return driver.findElement(By.id(targetId));
    }

    /** Text of the index link marked aria-current="true" (the part in view), or null. */
    public String currentIndexLink() {
        return findAll(INDEX_LINKS).stream().filter(a -> isTrue(a, "aria-current"))
                .map(BaseComponent::text).findFirst().orElse(null);
    }

    public List<Part> parts() {
        return findAll(PARTS).stream().map(Services::toPart).toList();
    }

    public List<WebElement> partElements() {
        return findAll(PARTS);
    }

    public String catalogueHeading() {
        return text(find(By.cssSelector("#all > h3")));
    }

    public List<Row> catalogueRows() {
        return rowElements().stream().map(Services::toRow).toList();
    }

    public int catalogueRowCount() {
        return rowElements().size();
    }

    public boolean isRowOpen(int index) {
        return rowElements().get(index).getDomAttribute("open") != null;
    }

    /** The bullets of a row, if the row is open and they are actually on screen. */
    public List<WebElement> visibleRowBullets(int index) {
        return rowElements().get(index).findElements(By.cssSelector("ul li")).stream()
                .filter(WebElement::isDisplayed).toList();
    }

    @Step("Toggle catalogue row {index}")
    public void toggleRow(int index) {
        boolean wasOpen = isRowOpen(index);
        ui.click(rowElements().get(index).findElement(By.tagName("summary")));
        waits.until("row " + index + (wasOpen ? " to close" : " to open"), d -> isRowOpen(index) != wasOpen);
    }

    private List<WebElement> rowElements() {
        return findAll(CATALOGUE_ROWS);
    }

    private static Part toPart(WebElement article) {
        List<String> bullets = article.findElements(By.cssSelector("ul[data-ticks] li")).stream()
                .map(BaseComponent::text).toList();
        List<WebElement> notes = article.findElements(By.cssSelector(":scope > p"));
        return new Part(article.getDomAttribute("id"), text(article.findElement(By.tagName("h3"))), bullets,
                notes.isEmpty() ? "" : text(notes.get(notes.size() - 1)));
    }

    private static Row toRow(WebElement details) {
        List<WebElement> spans = details.findElements(By.cssSelector("summary > span > span"));
        List<String> bullets = details.findElements(By.cssSelector("ul li")).stream().map(BaseComponent::text).toList();
        return new Row(spans.isEmpty() ? "" : text(spans.get(0)), spans.size() < 2 ? "" : text(spans.get(1)), bullets);
    }
}
