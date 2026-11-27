package com.penstone.qa.tests;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.stream.IntStream;

import com.penstone.qa.base.BaseTest;
import com.penstone.qa.base.Groups;
import com.penstone.qa.components.Faq;
import io.qameta.allure.Description;
import io.qameta.allure.Feature;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

/** FAQ. The brief expected eight questions; the site has seven. */
@Feature("FAQ")
public class FaqTest extends BaseTest {

    @DataProvider(name = "questions")
    public Object[][] questions() {
        return IntStream.range(0, CONTENT.faq().size())
                .mapToObj(i -> new Object[] {i, CONTENT.faq().get(i)})
                .toArray(Object[][]::new);
    }

    @Test(groups = Groups.REGRESSION)
    @Description("The FAQ lists the site's questions, all closed to start with")
    public void questionsMatchTheSite() {
        Faq faq = openHome().faq();
        assertThat(faq.count()).isEqualTo(CONTENT.faq().size());
        assertThat(faq.questions()).isEqualTo(CONTENT.faq());
        for (int i = 0; i < faq.count(); i++) {
            assertThat(faq.isOpen(i)).as("question %d starts closed", i + 1).isFalse();
        }
    }

    @Test(groups = Groups.REGRESSION, dataProvider = "questions")
    @Description("Each question opens to a non-empty answer and closes again")
    public void questionExpandsAndCollapses(int index, String question) {
        Faq faq = openHome().faq();
        assertThat(faq.questions().get(index)).isEqualTo(question);
        assertThat(faq.isAnswerDisplayed(index)).as("answer hidden while closed").isFalse();

        faq.open(index);
        assertThat(faq.isOpen(index)).isTrue();
        assertThat(faq.visibleAnswer(index)).as("answer to '%s'", question).isNotBlank();

        faq.close(index);
        assertThat(faq.isOpen(index)).isFalse();
        assertThat(faq.isAnswerDisplayed(index)).as("answer hidden again").isFalse();
    }
}
