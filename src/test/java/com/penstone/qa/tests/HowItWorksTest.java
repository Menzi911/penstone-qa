package com.penstone.qa.tests;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import com.penstone.qa.base.BaseTest;
import com.penstone.qa.base.Groups;
import com.penstone.qa.components.HowItWorks;
import com.penstone.qa.data.SiteContent;
import io.qameta.allure.Description;
import io.qameta.allure.Feature;
import org.openqa.selenium.WebElement;
import org.testng.annotations.Test;

/** How it works: the site's numbered list (01-05), where the brief expected numbered service cards. */
@Feature("How it works")
public class HowItWorksTest extends BaseTest {

    @Test(groups = Groups.REGRESSION)
    @Description("Five steps numbered 01 to 05, each with a heading and a line of text")
    public void fiveNumberedSteps() {
        HowItWorks how = openHome().howItWorks();
        List<HowItWorks.Step> steps = how.steps();

        assertThat(steps).extracting(HowItWorks.Step::number)
                .isEqualTo(CONTENT.steps().stream().map(SiteContent.Step::number).toList());
        assertThat(steps).extracting(HowItWorks.Step::heading)
                .isEqualTo(CONTENT.steps().stream().map(SiteContent.Step::heading).toList());
        assertThat(steps).allSatisfy(s -> assertThat(s.text()).as("step %s text", s.number()).isNotBlank());
    }

    @Test(groups = Groups.REGRESSION)
    @Description("Every step is visible once scrolled to, and the section ends with a CTA to the form")
    public void stepsVisibleAndCtaPresent() {
        HowItWorks how = openHome().howItWorks();
        for (WebElement step : how.stepElements()) {
            how.ui().scrollToCenter(step);
            assertThat(step.isDisplayed()).isTrue();
        }
        assertThat(how.cta().getDomAttribute("href")).isEqualTo("#contact");
        assertThat(how.cta().getText().trim()).isEqualTo("Book a free audit");
    }
}
