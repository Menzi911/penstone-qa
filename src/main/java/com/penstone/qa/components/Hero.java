package com.penstone.qa.components;

import java.util.List;

import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

/** {@code section#top}: headline, two CTAs, Penny and the "What Penny did tonight" notifications. */
public class Hero extends BaseComponent {

    private static final By HEADLINE = By.tagName("h1");
    private static final By AUDIT_CTA = By.cssSelector("a[href='#contact']");
    private static final By DAY_CTA = By.cssSelector("a[href='#day']");
    private static final By NOTIFICATIONS = By.cssSelector("ul[data-nstack] li");

    public record Notification(String title, String detail) {
    }

    public Hero(WebDriver driver) {
        super(driver, By.id("top"));
    }

    public String headline() {
        return text(find(HEADLINE));
    }

    public WebElement auditCta() {
        return find(AUDIT_CTA);
    }

    public WebElement dayCta() {
        return find(DAY_CTA);
    }

    @Step("Click 'See a day at work first'")
    public void clickDayCta() {
        ui.click(dayCta());
    }

    public List<Notification> notifications() {
        return findAll(NOTIFICATIONS).stream()
                .map(li -> new Notification(text(li.findElement(By.tagName("b"))),
                        text(li.findElement(By.tagName("span")))))
                .toList();
    }
}
