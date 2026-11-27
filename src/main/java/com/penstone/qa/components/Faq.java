package com.penstone.qa.components;

import java.util.List;

import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

/** {@code section#faq}: questions as native {@code <details>} elements, plus an "Ask Penny" button. */
public class Faq extends BaseComponent {

    private static final By ITEMS = By.cssSelector("[data-faq] details");

    public Faq(WebDriver driver) {
        super(driver, By.id("faq"));
    }

    public int count() {
        return items().size();
    }

    public List<String> questions() {
        return items().stream().map(d -> text(d.findElement(By.tagName("summary")))).toList();
    }

    public boolean isOpen(int index) {
        return items().get(index).getDomAttribute("open") != null;
    }

    /** The answer text as shown on screen (empty while the item is closed). */
    public String visibleAnswer(int index) {
        WebElement answer = items().get(index).findElement(By.cssSelector(":scope > div"));
        return answer.isDisplayed() ? answer.getText().trim() : "";
    }

    public boolean isAnswerDisplayed(int index) {
        return items().get(index).findElement(By.cssSelector(":scope > div")).isDisplayed();
    }

    @Step("Open FAQ {index}")
    public void open(int index) {
        if (!isOpen(index)) {
            toggle(index);
        }
        waits.until("FAQ " + index + " answer to show", d -> isAnswerDisplayed(index));
    }

    @Step("Close FAQ {index}")
    public void close(int index) {
        if (isOpen(index)) {
            toggle(index);
        }
        waits.until("FAQ " + index + " answer to hide", d -> !isAnswerDisplayed(index));
    }

    private void toggle(int index) {
        boolean wasOpen = isOpen(index);
        ui.click(items().get(index).findElement(By.tagName("summary")));
        waits.until("FAQ " + index + (wasOpen ? " to close" : " to open"), d -> isOpen(index) != wasOpen);
    }

    private List<WebElement> items() {
        return findAll(ITEMS);
    }
}
