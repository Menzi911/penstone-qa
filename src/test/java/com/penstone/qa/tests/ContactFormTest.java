package com.penstone.qa.tests;

import static com.penstone.qa.components.ContactForm.Field.BUSINESS;
import static com.penstone.qa.components.ContactForm.Field.MORE;
import static com.penstone.qa.components.ContactForm.Field.NAME;
import static com.penstone.qa.components.ContactForm.Field.NEED;
import static com.penstone.qa.components.ContactForm.Field.PHONE;
import static org.assertj.core.api.Assertions.assertThat;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.EnumSet;
import java.util.Set;

import com.penstone.qa.base.BaseTest;
import com.penstone.qa.base.Groups;
import com.penstone.qa.components.ContactForm;
import com.penstone.qa.components.ContactForm.Field;
import com.penstone.qa.data.SiteContent.Errors;
import com.penstone.qa.data.SiteContent.NeedOption;
import io.qameta.allure.Description;
import io.qameta.allure.Feature;
import org.assertj.core.api.SoftAssertions;
import org.openqa.selenium.WebElement;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

/**
 * Contact form, validation only (this is the live site). Every default test leaves at least one required
 * field empty or invalid, so the site's script blocks the submit. On top of that, window.open is replaced
 * by a recorder, so even a submit that got through couldn't open WhatsApp.
 * The one complete submit is in the excluded {@code submits-data} group.
 */
@Feature("Contact form")
public class ContactFormTest extends BaseTest {

    private static final Errors ERRORS = CONTENT.contact().errors();
    private static final String VALID_PHONE = "082 000 0000";

    @DataProvider(name = "invalidPhones")
    public Object[][] invalidPhones() {
        return CONTENT.contact().invalidPhones().stream().map(p -> new Object[] {p}).toArray(Object[][]::new);
    }

    @DataProvider(name = "validPhones")
    public Object[][] validPhones() {
        return CONTENT.contact().validPhones().stream().map(p -> new Object[] {p}).toArray(Object[][]::new);
    }

    @DataProvider(name = "requiredFields")
    public Object[][] requiredFields() {
        return new Object[][] {{NAME, ERRORS.name()}, {BUSINESS, ERRORS.business()},
                {PHONE, ERRORS.phoneEmpty()}, {NEED, ERRORS.need()}};
    }

    @Test(groups = Groups.REGRESSION)
    @Description("Submitting the empty form shows an error for each required field and keeps the form")
    public void emptySubmitShowsEveryRequiredError() {
        ContactForm form = openForm();
        form.submit();

        SoftAssertions soft = new SoftAssertions();
        soft.assertThat(form.waitForError(NAME)).isEqualTo(ERRORS.name());
        soft.assertThat(form.error(BUSINESS)).isEqualTo(ERRORS.business());
        soft.assertThat(form.error(PHONE)).isEqualTo(ERRORS.phoneEmpty());
        soft.assertThat(form.error(NEED)).isEqualTo(ERRORS.need());
        for (Field f : EnumSet.of(NAME, BUSINESS, PHONE, NEED)) {
            soft.assertThat(form.isMarkedInvalid(f)).as("%s aria-invalid", f).isTrue();
        }
        soft.assertThat(form.focusedId()).as("focus moves to the first invalid field").isEqualTo(NAME.inputId());
        soft.assertThat(form.isFormDisplayed()).as("form still shown").isTrue();
        soft.assertThat(form.isDoneShown()).as("thank-you panel").isFalse();
        soft.assertThat(form.openedUrls()).as("WhatsApp opened").isEmpty();
        soft.assertAll();
    }

    @Test(groups = Groups.REGRESSION, dataProvider = "requiredFields")
    @Description("Leaving out any one required field blocks the submit with that field's error only")
    public void eachRequiredFieldIsEnforcedOnItsOwn(Field missing, String expectedError) {
        ContactForm form = openForm();
        fillAllExcept(form, missing);
        form.submit();

        assertThat(form.waitForError(missing)).isEqualTo(expectedError);
        assertThat(form.isMarkedInvalid(missing)).isTrue();
        for (Field other : EnumSet.complementOf(EnumSet.of(missing, MORE))) {
            assertThat(form.error(other)).as("no error on %s", other).isEmpty();
        }
        assertThat(form.isDoneShown()).isFalse();
        assertThat(form.openedUrls()).isEmpty();
    }

    @Test(groups = Groups.REGRESSION)
    @Description("Name, business and WhatsApp number are required, labelled and tied to their error text")
    public void requiredFieldsAreLabelledAndDescribed() {
        ContactForm form = openForm();
        SoftAssertions soft = new SoftAssertions();
        soft.assertThat(form.label(NAME)).isEqualTo("Your name");
        soft.assertThat(form.label(BUSINESS)).isEqualTo("Business name");
        soft.assertThat(form.label(PHONE)).isEqualTo("WhatsApp number");
        soft.assertThat(form.needLegend()).isEqualTo("What would help most?");
        for (Field f : EnumSet.of(NAME, BUSINESS, PHONE)) {
            soft.assertThat(form.isRequired(f)).as("%s required", f).isTrue();
            soft.assertThat(form.describedBy(f)).as("%s aria-describedby", f).contains(f.errorId());
        }
        soft.assertThat(form.describedBy(NEED)).contains(NEED.errorId());
        soft.assertThat(form.input(PHONE).getDomAttribute("type")).isEqualTo("tel");
        soft.assertThat(form.submitText()).isEqualTo("Book my audit");
        soft.assertAll();
    }

    @Test(groups = Groups.REGRESSION, dataProvider = "invalidPhones")
    @Description("A WhatsApp number that isn't a South African mobile number is rejected")
    public void invalidPhoneIsRejected(String phone) {
        ContactForm form = openForm();
        form.fill(PHONE, phone).submit();

        assertThat(form.waitForError(PHONE)).as("error for '%s'", phone).isEqualTo(ERRORS.phoneFormat());
        assertThat(form.isMarkedInvalid(PHONE)).isTrue();
        assertThat(form.openedUrls()).isEmpty();
    }

    @Test(groups = Groups.REGRESSION, dataProvider = "validPhones")
    @Description("Common ways of writing a South African number are accepted (checked with the name left empty, so nothing submits)")
    public void validPhoneIsAccepted(String phone) {
        ContactForm form = openForm();
        form.fill(PHONE, phone).submit();

        form.waitForError(NAME); // proves validation ran
        assertThat(form.error(PHONE)).as("error for '%s'", phone).isEmpty();
        assertThat(form.isMarkedInvalid(PHONE)).isFalse();
        assertThat(form.isDoneShown()).isFalse();
    }

    @Test(groups = Groups.REGRESSION)
    @Description("A name of only spaces doesn't count")
    public void whitespaceOnlyNameIsRejected() {
        ContactForm form = openForm();
        form.fill(NAME, "   ").fill(BUSINESS, "   ").submit();
        assertThat(form.waitForError(NAME)).isEqualTo(ERRORS.name());
        assertThat(form.error(BUSINESS)).isEqualTo(ERRORS.business());
    }

    @Test(groups = Groups.REGRESSION)
    @Description("Errors disappear as soon as each field is corrected")
    public void errorsClearWhenCorrected() {
        ContactForm form = openForm();
        form.submit();
        form.waitForError(NAME);

        form.fill(NAME, "Thandi");
        form.waitForNoError(NAME);
        assertThat(form.isMarkedInvalid(NAME)).isFalse();

        form.fill(BUSINESS, "Thandi's Salon");
        form.waitForNoError(BUSINESS);

        form.fill(PHONE, VALID_PHONE);
        form.waitForNoError(PHONE);

        form.chooseNeed("both");
        form.waitForNoError(NEED);
        assertThat(form.isMarkedInvalid(NEED)).isFalse();
    }

    @Test(groups = Groups.REGRESSION)
    @Description("'What would help most?' offers the expected options, none picked by default, one at a time")
    public void needOptionsMatchAndAreExclusive() {
        ContactForm form = openForm();
        assertThat(form.needValues()).isEqualTo(CONTENT.contact().needOptions().stream().map(NeedOption::value).toList());
        assertThat(form.needLabels()).isEqualTo(CONTENT.contact().needOptions().stream().map(NeedOption::label).toList());
        assertThat(form.selectedNeed()).as("nothing picked by default").isNull();

        for (NeedOption option : CONTENT.contact().needOptions()) {
            form.chooseNeed(option.value());
            assertThat(form.selectedNeed()).isEqualTo(option.value());
        }
    }

    @Test(groups = Groups.REGRESSION)
    @Description("The optional 'Anything else?' box takes free text, including line breaks, and isn't required")
    public void optionalFieldAcceptsInput() {
        ContactForm form = openForm();
        assertThat(form.label(MORE)).contains("Optional");
        assertThat(form.isRequired(MORE)).isFalse();

        String text = "We open at 8.\nSaturdays too, and we'd like WhatsApp bookings.";
        form.fill(MORE, text);
        assertThat(form.value(MORE)).isEqualTo(text);

        form.submit(); // still blocked by the empty required fields
        form.waitForError(NAME);
        assertThat(form.value(MORE)).as("text kept after a blocked submit").isEqualTo(text);
    }

    @Test(groups = Groups.REGRESSION)
    @Description("Text typed into the required fields is kept as typed")
    public void requiredFieldsAcceptInput() {
        ContactForm form = openForm();
        form.fill(NAME, "Thandi Mokoena").fill(BUSINESS, "Mokoena Plumbing").fill(PHONE, VALID_PHONE);
        assertThat(form.value(NAME)).isEqualTo("Thandi Mokoena");
        assertThat(form.value(BUSINESS)).isEqualTo("Mokoena Plumbing");
        assertThat(form.value(PHONE)).isEqualTo(VALID_PHONE);
    }

    @Test(groups = Groups.REGRESSION)
    @Description("Guardrail check: the form has no hidden input (a honeypot) that tests could fill by mistake")
    public void formHasNoHiddenTextInputs() {
        ContactForm form = openForm();
        for (WebElement input : form.formTextInputs()) {
            form.ui().scrollToCenter(input);
            assertThat(input.isDisplayed())
                    .as("input #%s is visible. If the site adds a honeypot, update this test and never fill it.",
                            input.getDomAttribute("id"))
                    .isTrue();
        }
    }

    @Test(groups = {Groups.REGRESSION, Groups.SUBMITS_DATA})
    @Description("LIVE: a complete form shows the thank-you panel and opens WhatsApp with the details typed in. "
            + "window.open is captured, so no WhatsApp tab opens and nothing is sent.")
    public void validSubmitShowsThanksAndPrefilledWhatsApp() {
        ContactForm form = openForm();
        form.fill(NAME, "QA Test").fill(BUSINESS, "Automated test, please ignore").fill(PHONE, VALID_PHONE)
                .chooseNeed("unsure");
        form.submitComplete();

        form.waits().until("thank-you panel", d -> form.isDoneShown());
        assertThat(form.thanksText()).isEqualTo("Thanks, QA.");
        assertThat(form.openedUrls()).hasSize(1);
        String opened = form.openedUrls().get(0);
        assertThat(opened).startsWith("https://wa.me/" + CONTENT.whatsapp().number() + "?text=");
        assertThat(form.doneWhatsappHref()).isEqualTo(opened);
        String message = URLDecoder.decode(opened.substring(opened.indexOf("?text=") + 6), StandardCharsets.UTF_8);
        assertThat(message).contains("Name: QA Test", "Business: Automated test, please ignore",
                "My WhatsApp: " + VALID_PHONE, "Help with: Not sure yet");
    }

    private ContactForm openForm() {
        ContactForm form = openHome().contactForm();
        form.scrollIntoView();
        form.captureWindowOpen();
        return form;
    }

    private static void fillAllExcept(ContactForm form, Field missing) {
        Set<Field> fill = EnumSet.of(NAME, BUSINESS, PHONE, NEED);
        fill.remove(missing);
        if (fill.contains(NAME)) {
            form.fill(NAME, "QA Test");
        }
        if (fill.contains(BUSINESS)) {
            form.fill(BUSINESS, "QA Business");
        }
        if (fill.contains(PHONE)) {
            form.fill(PHONE, VALID_PHONE);
        }
        if (fill.contains(NEED)) {
            form.chooseNeed("website");
        }
    }
}
