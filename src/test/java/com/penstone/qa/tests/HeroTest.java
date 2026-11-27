package com.penstone.qa.tests;

import static org.assertj.core.api.Assertions.assertThat;

import com.penstone.qa.base.BaseTest;
import com.penstone.qa.base.Groups;
import com.penstone.qa.components.Hero;
import io.qameta.allure.Description;
import io.qameta.allure.Feature;
import org.testng.annotations.Test;

@Feature("Hero")
public class HeroTest extends BaseTest {

    @Test(groups = Groups.REGRESSION)
    @Description("Headline and both CTAs, pointing at the contact form and the day section")
    public void headlineAndCtas() {
        Hero hero = openHome().hero();
        assertThat(hero.headline()).isEqualTo(CONTENT.heroHeadline());

        assertThat(hero.auditCta().isDisplayed()).isTrue();
        assertThat(hero.auditCta().getText().trim()).isEqualTo("Book a free audit");
        assertThat(hero.auditCta().getDomAttribute("href")).isEqualTo("#contact");

        assertThat(hero.dayCta().isDisplayed()).isTrue();
        assertThat(hero.dayCta().getText().trim()).isEqualTo("See a day at work first");
        assertThat(hero.dayCta().getDomAttribute("href")).isEqualTo("#day");
    }

    @Test(groups = Groups.REGRESSION)
    @Description("'What Penny did tonight' lists each notification with a detail line")
    public void notificationStack() {
        Hero hero = openHome().hero();
        assertThat(hero.notifications()).extracting(Hero.Notification::title)
                .isEqualTo(CONTENT.heroNotifications());
        assertThat(hero.notifications()).allSatisfy(n -> assertThat(n.detail()).isNotBlank());
    }
}
