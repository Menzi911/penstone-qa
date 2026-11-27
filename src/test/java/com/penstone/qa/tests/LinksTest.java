package com.penstone.qa.tests;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import com.penstone.qa.base.BaseTest;
import com.penstone.qa.base.Groups;
import com.penstone.qa.pages.HomePage;
import com.penstone.qa.utils.LinkChecker;
import io.qameta.allure.Description;
import io.qameta.allure.Feature;
import org.assertj.core.api.SoftAssertions;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.testng.annotations.Test;

@Feature("Links")
public class LinksTest extends BaseTest {

    @Test(groups = Groups.REGRESSION)
    @Description("Every WhatsApp link goes to Penstone's number on wa.me and opens in a new tab")
    public void whatsappLinksUseTheRightNumberAndNewTab() {
        HomePage page = openHome();
        List<WebElement> links = page.whatsappLinks();
        assertThat(links).as("WhatsApp links").isNotEmpty();

        String prefix = "https://wa.me/" + CONTENT.whatsapp().number();
        SoftAssertions soft = new SoftAssertions();
        for (WebElement a : links) {
            String href = a.getDomAttribute("href");
            soft.assertThat(href).as("href").matches(java.util.regex.Pattern.quote(prefix) + "(\\?text=.+)?");
            soft.assertThat(a.getDomAttribute("target")).as("target of %s", href).isEqualTo("_blank");
            soft.assertThat(a.getDomAttribute("rel")).as("rel of %s", href).contains("noopener");
        }
        soft.assertAll();
    }

    @Test(groups = Groups.REGRESSION)
    @Description("The number printed in the contact section is the number the links dial")
    public void displayedWhatsappNumberMatchesLinks() {
        HomePage page = openHome();
        String contactText = page.section("contact").getDomProperty("textContent");
        assertThat(contactText).contains(CONTENT.whatsapp().display());

        String international = "27" + CONTENT.whatsapp().display().replaceAll("\\D", "").substring(1);
        assertThat(international).isEqualTo(CONTENT.whatsapp().number());
    }

    @Test(groups = Groups.REGRESSION)
    @Description("Every in-page link points at an element that exists")
    public void inPageLinksHaveTargets() {
        HomePage page = openHome();
        List<String> hrefs = page.anchorHrefs();
        assertThat(hrefs).isNotEmpty();
        SoftAssertions soft = new SoftAssertions();
        for (String href : hrefs) {
            soft.assertThat(href).as("bare '#' link").isNotEqualTo("#");
            if (href.length() > 1) {
                soft.assertThat(driver().findElements(By.id(href.substring(1)))).as("target of %s", href).hasSize(1);
            }
        }
        soft.assertAll();
    }

    @Test(groups = Groups.REGRESSION)
    @Description("No link, image, script, stylesheet or icon on the page is broken (HTTP < 400). "
            + "wa.me links are checked for shape only, not loaded.")
    public void noBrokenLinksOrImages() {
        HomePage page = openHome();
        // Bring every image into view so lazy ones load before decoding is checked
        for (WebElement section : driver().findElements(By.cssSelector("main > section, footer"))) {
            page.ui().scrollToCenter(section);
        }
        assertThat(page.brokenImages()).as("images that failed to decode").isEmpty();

        List<String> urls = page.resourceUrls().stream()
                .map(u -> u.contains("#") ? u.substring(0, u.indexOf('#')) : u)
                .filter(u -> !u.startsWith("https://wa.me/"))
                .distinct()
                .toList();
        assertThat(urls).isNotEmpty();

        List<LinkChecker.Result> broken = new LinkChecker().check(urls).stream().filter(r -> !r.ok()).toList();
        assertThat(broken).as("broken URLs out of %d checked", urls.size()).isEmpty();
    }
}
