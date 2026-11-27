package com.penstone.qa.tests;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import com.penstone.qa.base.BaseTest;
import com.penstone.qa.base.Groups;
import com.penstone.qa.data.SiteContent.Link;
import com.penstone.qa.pages.HomePage;
import io.qameta.allure.Description;
import io.qameta.allure.Feature;
import org.assertj.core.api.SoftAssertions;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebElement;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

/**
 * Header links, logo, skip link and every link to the contact form. Runs at desktop size and again at
 * 390x844, where the header links live in the menu.
 */
@Feature("Navigation")
public class NavigationTest extends BaseTest {

    @DataProvider(name = "navLinks")
    public Object[][] navLinks() {
        return CONTENT.nav().stream().map(l -> new Object[] {l}).toArray(Object[][]::new);
    }

    @Test(groups = Groups.REGRESSION)
    @Description("The header offers exactly the site's sections, in order")
    public void headerLinksMatchTheSite() {
        HomePage page = openHome();
        List<String> expected = CONTENT.nav().stream().map(Link::text).toList();
        assertThat(page.header().navLinkTexts()).isEqualTo(expected);
        assertThat(page.header().menuLinkTexts()).as("menu links").isEqualTo(expected);
        assertThat(page.header().navLinkHrefs())
                .isEqualTo(CONTENT.nav().stream().map(l -> "#" + l.target()).toList());
    }

    @Test(groups = Groups.REGRESSION, dataProvider = "navLinks")
    @Description("Each header link scrolls its section into place, with its heading clear of the fixed header")
    public void headerLinkScrollsToItsSection(Link link) {
        HomePage page = openHome();
        page.header().goTo(link.text());

        page.waitForSectionInPlace(link.target());
        assertThat(page.locationHash()).isEqualTo("#" + link.target());
        assertThat(page.headingTop(link.target()))
                .as("heading of #%s is below the fixed header", link.target())
                .isGreaterThanOrEqualTo(page.header().height() - 1);
        if (page.header().usesMenu()) {
            assertThat(page.header().isMenuOpen()).as("menu closes after a link is chosen").isFalse();
        }
    }

    @Test(groups = Groups.REGRESSION)
    @Description("The header logo brings the visitor back to the top")
    public void headerLogoReturnsToTop() {
        HomePage page = openHome();
        page.header().goTo(CONTENT.nav().get(CONTENT.nav().size() - 1).text());
        page.waitForSectionInPlace(CONTENT.nav().get(CONTENT.nav().size() - 1).target());

        page.header().clickLogo();
        page.waitForSectionInPlace("top");
        assertThat(page.ui().scrollY()).isZero();
        assertThat(page.locationHash()).isEqualTo("#top");
    }

    @Test(groups = Groups.REGRESSION)
    @Description("The footer logo brings the visitor back to the top")
    public void footerLogoReturnsToTop() {
        HomePage page = openHome();
        page.footer().clickLogo();
        page.waitForSectionInPlace("top");
        assertThat(page.ui().scrollY()).isZero();
    }

    @Test(groups = Groups.REGRESSION)
    @Description("The header's 'Book a free audit' lands on the contact form")
    public void headerCtaLandsOnContactForm() {
        HomePage page = openHome();
        page.header().clickCta();
        assertLandedOnForm(page);
    }

    @Test(groups = Groups.REGRESSION)
    @Description("The header CTA stays out of the way while the hero's own CTA or the form is on screen")
    public void headerCtaOnlyShowsBetweenHeroAndForm() {
        HomePage page = openHome();
        if (page.header().usesMenu()) {
            throw new org.testng.SkipException("On phones the header CTA lives in the menu");
        }
        assertThat(page.header().isCtaShown()).as("CTA at the top, next to the hero CTA").isFalse();

        page.ui().js("document.getElementById('services').scrollIntoView({block: 'start', behavior: 'instant'});");
        page.waits().until("header CTA to show past the hero", d -> page.header().isCtaShown());

        page.ui().js("document.getElementById('contact').scrollIntoView({block: 'start', behavior: 'instant'});");
        page.waits().until("header CTA to step aside at the form", d -> !page.header().isCtaShown());
    }

    @Test(groups = Groups.REGRESSION)
    @Description("Every visible link to #contact lands on the contact form")
    public void everyContactLinkLandsOnTheForm() {
        HomePage page = openHome();
        List<WebElement> links = page.visibleContactLinks();
        assertThat(links).as("visible links to #contact").isNotEmpty();
        assertThat(links).as("hero and How it works CTAs are among them")
                .anyMatch(a -> isInside(a, "top"))
                .anyMatch(a -> isInside(a, "how"));

        SoftAssertions soft = new SoftAssertions();
        for (int i = 0; i < links.size(); i++) {
            page.ui().scrollToTop();
            page.waits().scrollSettled();
            WebElement link = page.visibleContactLinks().get(i);
            String where = describe(link);
            page.ui().click(link);
            soft.assertThatCode(() -> assertLandedOnForm(page)).as("CTA %s", where).doesNotThrowAnyException();
        }
        soft.assertAll();
    }

    @Test(groups = Groups.REGRESSION)
    @Description("The hero's 'See a day at work first' goes to the day section")
    public void heroDayCtaGoesToDaySection() {
        HomePage page = openHome();
        page.hero().clickDayCta();
        page.waitForSectionInPlace("day");
    }

    @Test(groups = Groups.REGRESSION)
    @Description("Keyboard users can skip straight to the main content")
    public void skipLinkMovesToMainContent() {
        HomePage page = openHome();
        WebElement skip = driver().findElement(By.cssSelector("a[href='#main']"));
        assertThat(driver().findElements(By.id("main"))).as("#main exists").hasSize(1);
        assertThat(skip.getDomProperty("textContent").trim()).isEqualTo("Skip to content");

        skip.sendKeys(Keys.ENTER);
        page.waits().until("hash to become #main", d -> "#main".equals(page.locationHash()));
    }

    private static void assertLandedOnForm(HomePage page) {
        page.waitForSectionInPlace("contact");
        assertThat(page.contactForm().isFormDisplayed()).as("contact form visible").isTrue();
        boolean inView = (Boolean) page.ui().js("""
                const r = arguments[0].getBoundingClientRect();
                return r.top < window.innerHeight && r.bottom > 0;
                """, page.contactForm().form());
        assertThat(inView).as("contact form on screen").isTrue();
    }

    private boolean isInside(WebElement link, String sectionId) {
        return (Boolean) home().ui().js("return !!arguments[0].closest('#' + arguments[1]);", link, sectionId);
    }

    private String describe(WebElement link) {
        return String.valueOf(home().ui().js("""
                const a = arguments[0];
                const where = a.closest('header') ? 'header' : (a.closest('[id]') || {}).id;
                return '"' + a.textContent.trim() + '" in ' + where;
                """, link));
    }
}
