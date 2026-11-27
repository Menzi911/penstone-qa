package com.penstone.qa.components;

import java.util.List;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

/** {@code section#how}: five numbered steps on a "plan" sheet, and a CTA to the contact form. */
public class HowItWorks extends BaseComponent {

    private static final By STEPS = By.cssSelector("li[data-step]");
    private static final By CTA = By.cssSelector("a[href='#contact']");

    public record Step(String number, String heading, String text) {
    }

    public HowItWorks(WebDriver driver) {
        super(driver, By.id("how"));
    }

    public List<Step> steps() {
        return findAll(STEPS).stream()
                .map(li -> new Step(text(li.findElement(By.cssSelector(":scope > span"))),
                        text(li.findElement(By.tagName("h3"))),
                        text(li.findElement(By.tagName("p")))))
                .toList();
    }

    public List<WebElement> stepElements() {
        return findAll(STEPS);
    }

    public WebElement cta() {
        return find(CTA);
    }
}
