package com.penstone.qa.components;

import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

public class Footer extends BaseComponent {

    private static final By LOGO = By.cssSelector("a[href='#top']");
    private static final By COPYRIGHT = By.cssSelector(".footer__copy");

    public Footer(WebDriver driver) {
        super(driver, By.tagName("footer"));
    }

    public WebElement logo() {
        return find(LOGO);
    }

    @Step("Click the footer logo")
    public void clickLogo() {
        ui.click(logo());
    }

    public String copyright() {
        return text(find(COPYRIGHT));
    }
}
