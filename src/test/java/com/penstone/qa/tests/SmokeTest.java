package com.penstone.qa.tests;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import com.penstone.qa.base.BaseTest;
import com.penstone.qa.base.Groups;
import com.penstone.qa.config.Config;
import com.penstone.qa.driver.ConsoleMessage;
import com.penstone.qa.pages.HomePage;
import com.penstone.qa.utils.LinkChecker;
import io.qameta.allure.Description;
import io.qameta.allure.Feature;
import org.assertj.core.api.SoftAssertions;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.testng.annotations.Test;

@Feature("Smoke")
public class SmokeTest extends BaseTest {

    @Test(groups = {Groups.SMOKE, Groups.REGRESSION})
    @Description("The page answers HTTP 200 and loads with the right title and headline")
    public void pageLoadsWithTitleAndHeadline() {
        LinkChecker.Result http = new LinkChecker().check(Config.baseUrl());
        assertThat(http.status()).as("HTTP status of %s", Config.baseUrl()).isEqualTo(200);

        HomePage page = openHome();
        assertThat(page.title()).isEqualTo(CONTENT.title());
        assertThat(page.hero().headline()).isEqualTo(CONTENT.heroHeadline());
    }

    @Test(groups = {Groups.SMOKE, Groups.REGRESSION})
    @Description("No console errors or uncaught JavaScript exceptions while the page loads and settles")
    public void noSevereConsoleErrors() {
        HomePage page = openHome();
        page.waitUntilSettled();
        // Scroll through every section so scroll-triggered scripts run too
        for (By section : page.mainSections().values()) {
            page.ui().scrollToCenter(driver().findElement(section));
            page.waits().scrollSettled();
        }

        List<ConsoleMessage> severe = session().console().stream().filter(ConsoleMessage::isSevere).toList();
        assertThat(severe).as("severe console messages").isEmpty();
        assertThat(session().blockedRequests()).as("requests to the paid chat API").isEmpty();
    }

    @Test(groups = {Groups.SMOKE, Groups.REGRESSION})
    @Description("The page fits the screen width: no sideways scrolling (checked at desktop and phone sizes)")
    public void pageFitsTheViewportWidth() {
        HomePage page = openHome().waitUntilSettled();
        Number overflow = (Number) page.ui().js(
                "return document.documentElement.scrollWidth - document.documentElement.clientWidth;");
        assertThat(overflow.intValue()).as("horizontal overflow in px at %s", settings().viewport()).isLessThanOrEqualTo(0);
    }

    @Test(groups = {Groups.SMOKE, Groups.REGRESSION})
    @Description("Every main section of the page is present and visible")
    public void allMainSectionsVisible() {
        HomePage page = openHome();
        SoftAssertions soft = new SoftAssertions();
        for (Map.Entry<String, By> section : page.mainSections().entrySet()) {
            List<WebElement> found = driver().findElements(section.getValue());
            soft.assertThat(found).as("%s (%s) present", section.getKey(), section.getValue()).hasSize(1);
            if (!found.isEmpty()) {
                page.ui().scrollToCenter(found.get(0));
                soft.assertThat(found.get(0).isDisplayed()).as("%s visible", section.getKey()).isTrue();
            }
        }
        soft.assertAll();
    }
}
