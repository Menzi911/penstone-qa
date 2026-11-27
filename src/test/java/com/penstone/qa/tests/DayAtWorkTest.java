package com.penstone.qa.tests;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import com.penstone.qa.base.BaseTest;
import com.penstone.qa.base.Groups;
import com.penstone.qa.components.DayAtWork;
import com.penstone.qa.data.SiteContent.Business;
import com.penstone.qa.data.SiteContent.Moment;
import io.qameta.allure.Description;
import io.qameta.allure.Feature;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

/**
 * "A day at your business": the site's business selector (the brief's "Industries"). Picking a business
 * swaps the day's six moments, the time-jump buttons and the phone screens.
 */
@Feature("A day at work")
public class DayAtWorkTest extends BaseTest {

    @DataProvider(name = "businesses")
    public Object[][] businesses() {
        return CONTENT.businesses().stream().map(b -> new Object[] {b}).toArray(Object[][]::new);
    }

    @Test(groups = Groups.REGRESSION)
    @Description("Three businesses are offered and Plumber is shown first")
    public void offersThreeBusinessesWithPlumberFirst() {
        DayAtWork day = openHome().dayAtWork();
        assertThat(day.businessLabels()).isEqualTo(CONTENT.businesses().stream().map(Business::label).toList());
        assertThat(day.selectedBusiness()).isEqualTo("plumber");
        assertThat(day.shownMoments()).extracting(DayAtWork.Moment::business).containsOnly("plumber");
        assertThat(day.clock()).isEqualTo("07:10");
        assertThat(day.currentJump()).isZero();
    }

    @Test(groups = Groups.REGRESSION, dataProvider = "businesses")
    @Description("Picking a business shows its own six moments and updates the time jumps")
    public void pickingBusinessUpdatesTheDay(Business business) {
        DayAtWork day = openHome().dayAtWork();
        // Start from a different business so the change is real for every row, Plumber included
        String other = CONTENT.businesses().stream().map(Business::key)
                .filter(k -> !k.equals(business.key())).findFirst().orElseThrow();
        day.selectBusiness(other);
        day.selectBusiness(business.key());

        assertThat(day.selectedBusiness()).isEqualTo(business.key());

        List<DayAtWork.Moment> expected = business.moments().stream()
                .map(m -> new DayAtWork.Moment(business.key(), m.time(), m.kind(), m.heading()))
                .toList();
        assertThat(day.shownMoments()).isEqualTo(expected);
        assertThat(day.hiddenMomentBusinesses()).doesNotContain(business.key())
                .containsExactlyInAnyOrderElementsOf(CONTENT.businesses().stream().map(Business::key)
                        .filter(k -> !k.equals(business.key())).toList());

        assertThat(day.jumpTimes()).isEqualTo(business.moments().stream().map(Moment::time).toList());
        assertThat(day.jumpLabels())
                .isEqualTo(business.moments().stream().map(m -> m.time() + ", " + m.heading()).toList());
    }

    @Test(groups = Groups.REGRESSION)
    @Description("Each business has a phone screen per moment")
    public void everyBusinessHasAScreenPerMoment() {
        DayAtWork day = openHome().dayAtWork();
        for (Business b : CONTENT.businesses()) {
            assertThat(day.screenBusinesses()).filteredOn(b.key()::equals)
                    .as("screens for %s", b.label()).hasSize(b.moments().size());
        }
    }

    @Test(groups = Groups.REGRESSION)
    @Description("A time jump moves the clock to that moment and marks it as the current step")
    public void timeJumpMovesClockAndMarksStep() {
        DayAtWork day = openHome().dayAtWork();
        day.selectBusiness("security");
        List<Moment> moments = CONTENT.businesses().stream().filter(b -> b.key().equals("security"))
                .findFirst().orElseThrow().moments();

        for (int i : new int[] {4, 1, moments.size() - 1, 0}) {
            day.jumpTo(i);
            assertThat(day.clockAfterJump(moments.get(i).time())).isEqualTo(moments.get(i).time());
            int index = i;
            day.waits().until("jump " + i + " to be current", d -> day.currentJump() == index);
        }
    }
}
