package com.penstone.qa.tests;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import com.penstone.qa.base.BaseTest;
import com.penstone.qa.base.Groups;
import com.penstone.qa.components.Services;
import com.penstone.qa.data.SiteContent.ServicePart;
import com.penstone.qa.pages.HomePage;
import io.qameta.allure.Description;
import io.qameta.allure.Feature;
import org.assertj.core.api.SoftAssertions;
import org.openqa.selenium.WebElement;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

/**
 * Services. The brief expected six numbered cards; the site has three service parts with checklists and
 * a six-row "Everything we can set up" list. Both are covered here.
 */
@Feature("Services")
public class ServicesTest extends BaseTest {

    @DataProvider(name = "parts")
    public Object[][] parts() {
        return CONTENT.serviceParts().stream().map(p -> new Object[] {p}).toArray(Object[][]::new);
    }

    @Test(groups = Groups.REGRESSION)
    @Description("Three service parts, each with a heading, its checklist and a closing note")
    public void threePartsWithHeadingAndBullets() {
        Services services = openHome().services();
        List<Services.Part> parts = services.parts();

        assertThat(parts).extracting(Services.Part::id)
                .isEqualTo(CONTENT.serviceParts().stream().map(ServicePart::id).toList());
        SoftAssertions soft = new SoftAssertions();
        for (int i = 0; i < parts.size(); i++) {
            Services.Part actual = parts.get(i);
            ServicePart expected = CONTENT.serviceParts().get(i);
            soft.assertThat(actual.heading()).as("#%s heading", actual.id()).isEqualTo(expected.heading());
            soft.assertThat(actual.bullets()).as("#%s bullets", actual.id())
                    .hasSize(expected.bulletCount()).allSatisfy(b -> assertThat(b).isNotBlank());
            soft.assertThat(actual.note()).as("#%s note", actual.id()).isNotBlank();
        }
        soft.assertAll();
    }

    @Test(groups = Groups.REGRESSION)
    @Description("Each service part and its checklist is visible once scrolled to")
    public void partsAreVisible() {
        Services services = openHome().services();
        for (WebElement part : services.partElements()) {
            services.ui().scrollToCenter(part);
            assertThat(part.isDisplayed()).as("#%s visible", part.getDomAttribute("id")).isTrue();
        }
    }

    @Test(groups = Groups.REGRESSION, dataProvider = "parts")
    @Description("The services index jumps to each part and marks it as current")
    public void indexLinkJumpsToPart(ServicePart part) {
        HomePage page = openHome();
        Services services = page.services();
        assertThat(services.indexLinkTexts()).contains(part.indexText());

        WebElement target = services.clickIndexLink(part.indexText());
        page.waits().scrollSettled();
        page.waits().scrolledTo(target);
        assertThat(target.getDomAttribute("id")).isEqualTo(part.id());
        page.waits().until("'" + part.indexText() + "' to be the current index link",
                d -> part.indexText().equals(services.currentIndexLink()));
    }

    @Test(groups = Groups.REGRESSION)
    @Description("'Everything we can set up' lists six services, each with a name, a summary and bullets")
    public void catalogueHasSixRowsWithNameSummaryAndBullets() {
        Services services = openHome().services();
        assertThat(services.catalogueHeading()).isEqualTo("Everything we can set up");

        List<Services.Row> rows = services.catalogueRows();
        assertThat(rows).extracting(Services.Row::name).isEqualTo(CONTENT.serviceCatalogue());
        assertThat(rows).allSatisfy(r -> {
            assertThat(r.summary()).as("%s summary", r.name()).isNotBlank();
            assertThat(r.bullets()).as("%s bullets", r.name()).isNotEmpty().allSatisfy(b -> assertThat(b).isNotBlank());
        });
    }

    @Test(groups = Groups.REGRESSION)
    @Description("Each catalogue row opens to show its bullets and closes again")
    public void catalogueRowsExpandAndCollapse() {
        Services services = openHome().services();
        int rows = services.catalogueRowCount();
        assertThat(rows).isEqualTo(CONTENT.serviceCatalogue().size());

        SoftAssertions soft = new SoftAssertions();
        for (int i = 0; i < rows; i++) {
            String name = CONTENT.serviceCatalogue().get(i);
            soft.assertThat(services.isRowOpen(i)).as("%s starts closed", name).isFalse();
            soft.assertThat(services.visibleRowBullets(i)).as("%s bullets hidden while closed", name).isEmpty();

            services.toggleRow(i);
            soft.assertThat(services.isRowOpen(i)).as("%s open", name).isTrue();
            int index = i;
            services.waits().until(name + " bullets to show", d -> !services.visibleRowBullets(index).isEmpty());

            services.toggleRow(i);
            soft.assertThat(services.isRowOpen(i)).as("%s closed again", name).isFalse();
            services.waits().until(name + " bullets to hide", d -> services.visibleRowBullets(index).isEmpty());
        }
        soft.assertAll();
    }
}
