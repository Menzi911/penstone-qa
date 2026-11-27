package com.penstone.qa.tests;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;

import com.penstone.qa.base.BaseTest;
import com.penstone.qa.base.Groups;
import com.penstone.qa.components.Header;
import com.penstone.qa.data.SiteContent.Link;
import com.penstone.qa.pages.HomePage;
import io.qameta.allure.Description;
import io.qameta.allure.Feature;
import org.testng.SkipException;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

/** The phone menu. Needs a viewport under 1000px wide; the regression suite runs it at 390x844. */
@Feature("Responsive")
public class MobileMenuTest extends BaseTest {

    @DataProvider(name = "navLinks")
    public Object[][] navLinks() {
        return CONTENT.nav().stream().map(l -> new Object[] {l}).toArray(Object[][]::new);
    }

    @Test(groups = {Groups.REGRESSION, Groups.MOBILE})
    @Description("On a phone the header shows a menu button instead of the links")
    public void menuButtonReplacesHeaderLinks() {
        Header header = openMobile().header();
        assertThat(header.menuToggle().isDisplayed()).as("menu button visible").isTrue();
        assertThat(header.linksVisible()).as("header links visible").isFalse();
        assertThat(header.menuToggleLabel()).isEqualTo("Open menu");
        assertThat(header.isMenuOpen()).isFalse();
        assertThat(header.isMenuInert()).as("closed menu is inert").isTrue();
    }

    @Test(groups = {Groups.REGRESSION, Groups.MOBILE})
    @Description("Opening the menu shows every section link and the audit CTA")
    public void openMenuShowsAllLinks() {
        Header header = openMobile().header();
        header.openMenu();

        List<String> expected = new ArrayList<>(CONTENT.nav().stream().map(Link::text).toList());
        assertThat(header.menuLinkTexts()).isEqualTo(expected);
        assertThat(header.menuToggleLabel()).isEqualTo("Close menu");
        assertThat(header.isMenuInert()).as("open menu is interactive (not inert)").isFalse();
        for (String link : expected) {
            assertThat(header.menuLink(link).isDisplayed()).as("'%s' visible", link).isTrue();
        }
        assertThat(header.menuCta().isDisplayed()).as("menu CTA visible").isTrue();
        assertThat(header.menuCta().getText().trim()).isEqualTo(CONTENT.headerCta().text());
    }

    @Test(groups = {Groups.REGRESSION, Groups.MOBILE}, dataProvider = "navLinks")
    @Description("Each menu link goes to its section and closes the menu")
    public void menuLinkNavigatesAndCloses(Link link) {
        HomePage page = openMobile();
        page.header().openMenu();
        page.ui().click(page.header().menuLink(link.text()));

        page.waitForSectionInPlace(link.target());
        page.waits().until("menu to close", d -> !page.header().isMenuOpen());
        assertThat(page.header().isMenuInert()).isTrue();
    }

    @Test(groups = {Groups.REGRESSION, Groups.MOBILE})
    @Description("Escape closes the menu and returns focus to the menu button")
    public void escapeClosesMenu() {
        HomePage page = openMobile();
        page.header().openMenu();
        page.ui().pressEscape();

        page.waits().until("menu to close", d -> !page.header().isMenuOpen());
        assertThat(page.header().menuToggleLabel()).isEqualTo("Open menu");
        Boolean focused = (Boolean) page.ui().js("return document.activeElement === arguments[0];",
                page.header().menuToggle());
        assertThat(focused).as("focus back on the menu button").isTrue();
    }

    @Test(groups = {Groups.REGRESSION, Groups.MOBILE})
    @Description("The menu button closes the menu it opened")
    public void menuButtonClosesMenu() {
        Header header = openMobile().header();
        header.openMenu();
        header.closeMenu();
        assertThat(header.isMenuOpen()).isFalse();
        assertThat(header.isMenuInert()).isTrue();
    }

    private HomePage openMobile() {
        if (!settings().viewport().isMobile()) {
            throw new SkipException("Mobile menu tests need a viewport under 1000px (use -Dviewport=mobile)");
        }
        return openHome();
    }
}
