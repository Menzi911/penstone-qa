package com.penstone.qa.components;

import java.util.List;
import java.util.stream.Collectors;

import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

/**
 * {@code section#day}, "A day at your business". A switch picks the business (plumber, salon, security);
 * the day is six moments with a clock, time-jump buttons and a phone mock-up per moment.
 * This is the site's equivalent of the brief's "Industries" selector.
 */
public class DayAtWork extends BaseComponent {

    private static final By BUSINESS_BUTTONS = By.cssSelector("[data-biz-switch] button[data-biz-pick]");
    private static final By MOMENTS = By.cssSelector("article[data-moment]");
    private static final By JUMPS = By.cssSelector("button[data-jump]");
    private static final By CLOCK_DIGITS = By.cssSelector("[data-digit]");
    private static final By SCREENS = By.cssSelector("[data-screen]");

    /** One moment of the day: {@code kind} is "Your assistant", "Your website" or "Automatic reminders". */
    public record Moment(String business, String time, String kind, String heading) {
    }

    public DayAtWork(WebDriver driver) {
        super(driver, By.id("day"));
    }

    public List<String> businessKeys() {
        return findAll(BUSINESS_BUTTONS).stream().map(b -> b.getDomAttribute("data-biz-pick")).toList();
    }

    public List<String> businessLabels() {
        return findAll(BUSINESS_BUTTONS).stream().map(BaseComponent::text).toList();
    }

    /** The business whose button has aria-pressed="true". */
    public String selectedBusiness() {
        List<String> pressed = findAll(BUSINESS_BUTTONS).stream()
                .filter(b -> isTrue(b, "aria-pressed"))
                .map(b -> b.getDomAttribute("data-biz-pick"))
                .toList();
        if (pressed.size() != 1) {
            throw new AssertionError("Expected exactly one pressed business button, found " + pressed);
        }
        return pressed.get(0);
    }

    @Step("Pick business '{key}'")
    public void selectBusiness(String key) {
        WebElement button = find(By.cssSelector("[data-biz-switch] button[data-biz-pick='" + key + "']"));
        ui.click(button);
        waits.attributeIs(button, "aria-pressed", "true");
    }

    /** Moments the page currently presents (aria-hidden="false"). */
    public List<Moment> shownMoments() {
        return findAll(MOMENTS).stream()
                .filter(m -> "false".equals(m.getDomAttribute("aria-hidden")))
                .map(DayAtWork::toMoment)
                .toList();
    }

    /** Businesses of moments that are hidden from assistive tech (aria-hidden="true"). */
    public List<String> hiddenMomentBusinesses() {
        return findAll(MOMENTS).stream()
                .filter(m -> isTrue(m, "aria-hidden"))
                .map(m -> m.getDomAttribute("data-biz"))
                .distinct()
                .toList();
    }

    public List<String> jumpLabels() {
        return findAll(JUMPS).stream().map(j -> j.getDomAttribute("aria-label")).toList();
    }

    public List<String> jumpTimes() {
        return findAll(JUMPS).stream().map(BaseComponent::text).toList();
    }

    /** Index of the jump marked aria-current="step", or -1. */
    public int currentJump() {
        List<WebElement> jumps = findAll(JUMPS);
        for (int i = 0; i < jumps.size(); i++) {
            if ("step".equals(jumps.get(i).getDomAttribute("aria-current"))) {
                return i;
            }
        }
        return -1;
    }

    @Step("Jump to moment {index}")
    public void jumpTo(int index) {
        ui.click(findAll(JUMPS).get(index));
    }

    /** The big clock, e.g. "07:10". */
    public String clock() {
        String digits = findAll(CLOCK_DIGITS).stream().map(BaseComponent::text).collect(Collectors.joining());
        return digits.length() == 4 ? digits.substring(0, 2) + ":" + digits.substring(2) : digits;
    }

    public String clockAfterJump(String expected) {
        waits.until("clock to show " + expected, d -> expected.equals(clock()));
        return clock();
    }

    public List<String> screenBusinesses() {
        return findAll(SCREENS).stream().map(s -> s.getDomAttribute("data-biz")).toList();
    }

    private static Moment toMoment(WebElement m) {
        return new Moment(m.getDomAttribute("data-biz"), m.getDomAttribute("data-time"),
                text(m.findElement(By.tagName("p"))), text(m.findElement(By.tagName("h3"))));
    }
}
