package com.penstone.qa.components;

import java.util.List;

import com.penstone.qa.config.Config;
import io.qameta.allure.Step;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

/**
 * {@code section#contact}, "Book your free audit". The form has {@code novalidate}; the site's own script
 * checks it and writes errors into {@code #f-*-err}. A valid submit sends nothing to a server: it opens
 * WhatsApp with the details typed in and shows a thank-you panel.
 */
public class ContactForm extends BaseComponent {

    /** Required and optional fields, with their error element ids. */
    public enum Field {
        NAME("f-name", "f-name-err"),
        BUSINESS("f-business", "f-business-err"),
        PHONE("f-phone", "f-phone-err"),
        NEED(null, "f-need-err"),
        MORE("f-more", null);

        private final String inputId;
        private final String errorId;

        Field(String inputId, String errorId) {
            this.inputId = inputId;
            this.errorId = errorId;
        }

        public String inputId() {
            return inputId;
        }

        public String errorId() {
            return errorId;
        }
    }

    private static final By FORM = By.cssSelector("form[data-audit-form]");
    private static final By NEED_RADIOS = By.cssSelector("input[type='radio'][name='need']");
    private static final By NEED_FIELDSET = By.cssSelector("form[data-audit-form] fieldset");
    private static final By SUBMIT = By.cssSelector("form[data-audit-form] button[type='submit']");
    private static final By DONE = By.cssSelector("[data-audit-done]");
    private static final By THANKS = By.cssSelector("[data-audit-thanks]");
    private static final By DONE_WHATSAPP = By.cssSelector("a[data-audit-wa]");
    private static final By WHATSAPP_CTA = By.cssSelector("a[href^='https://wa.me/']:not([data-audit-wa])");
    private static final By PENNY_BUTTON = By.cssSelector("button[data-penny-toggle]");

    public ContactForm(WebDriver driver) {
        super(driver, By.id("contact"));
    }

    public WebElement form() {
        return find(FORM);
    }

    public boolean isFormDisplayed() {
        return form().isDisplayed();
    }

    public WebElement input(Field field) {
        if (field.inputId() == null) {
            throw new IllegalArgumentException(field + " is a radio group; use needOptions()");
        }
        return find(By.id(field.inputId()));
    }

    public String label(Field field) {
        return text(find(By.cssSelector("label[for='" + field.inputId() + "']")));
    }

    public String needLegend() {
        return text(find(By.cssSelector("form[data-audit-form] fieldset legend")));
    }

    @Step("Type '{text}' into {field}")
    public ContactForm fill(Field field, String text) {
        ui.type(input(field), text);
        return this;
    }

    public String value(Field field) {
        return input(field).getDomProperty("value");
    }

    /** Values of the "What would help most?" radios, in page order. */
    public List<String> needValues() {
        return findAll(NEED_RADIOS).stream().map(r -> r.getDomAttribute("value")).toList();
    }

    /** Visible labels of the radios, in page order. */
    public List<String> needLabels() {
        return findAll(NEED_RADIOS).stream()
                .map(r -> text(r.findElement(By.xpath("./ancestor::label[1]"))))
                .toList();
    }

    @Step("Choose need '{value}'")
    public ContactForm chooseNeed(String value) {
        WebElement radio = findAll(NEED_RADIOS).stream().filter(r -> value.equals(r.getDomAttribute("value")))
                .findFirst().orElseThrow(() -> new IllegalArgumentException("No need option '" + value + "'"));
        ui.click(radio.findElement(By.xpath("./ancestor::label[1]")));
        waits.until("radio '" + value + "' to be checked", d -> radio.isSelected());
        return this;
    }

    public String selectedNeed() {
        return findAll(NEED_RADIOS).stream().filter(WebElement::isSelected)
                .map(r -> r.getDomAttribute("value")).findFirst().orElse(null);
    }

    /**
     * Clicks "Book my audit". On an incomplete form the site's script blocks the submit and shows errors,
     * which is all the default suites ever do. A complete form is only submitted through
     * {@link #submitComplete()}, which the live guard protects.
     */
    @Step("Click 'Book my audit'")
    public void submit() {
        ui.click(find(SUBMIT));
    }

    /** Submits a completely filled-in form. Refuses unless the live guard is off ({@code -DallowLive=true}). */
    @Step("Submit the completed form")
    public void submitComplete() {
        if (!Config.allowLive()) {
            throw new IllegalStateException("Completing the contact form is only allowed with -DallowLive=true");
        }
        submit();
    }

    public String submitText() {
        return text(find(SUBMIT));
    }

    /** The error shown for a field ("" when there is none). */
    public String error(Field field) {
        return driver.findElement(By.id(field.errorId())).getText().trim();
    }

    /** Waits for the site's script to write an error for this field. */
    public String waitForError(Field field) {
        return waits.until("an error for " + field, d -> {
            String e = error(field);
            return e.isEmpty() ? null : e;
        });
    }

    public void waitForNoError(Field field) {
        waits.until("no error for " + field, d -> error(field).isEmpty());
    }

    /** aria-invalid on the field (for NEED, on its fieldset). */
    public boolean isMarkedInvalid(Field field) {
        WebElement el = field == Field.NEED ? find(NEED_FIELDSET) : input(field);
        return "true".equals(el.getDomAttribute("aria-invalid"));
    }

    public boolean isRequired(Field field) {
        return input(field).getDomAttribute("required") != null;
    }

    public String describedBy(Field field) {
        WebElement el = field == Field.NEED ? find(NEED_FIELDSET) : input(field);
        return el.getDomAttribute("aria-describedby");
    }

    /** id of the focused element, or "" */
    public String focusedId() {
        Object id = ui.js("return document.activeElement ? (document.activeElement.id || document.activeElement.name || '') : '';");
        return String.valueOf(id);
    }

    public boolean isDoneShown() {
        WebElement done = driver.findElement(DONE);
        return done.getDomAttribute("hidden") == null && done.isDisplayed();
    }

    public String thanksText() {
        return driver.findElement(THANKS).getText().trim();
    }

    public String doneWhatsappHref() {
        return driver.findElement(DONE_WHATSAPP).getDomAttribute("href");
    }

    public WebElement whatsappCta() {
        return find(WHATSAPP_CTA);
    }

    public WebElement pennyButton() {
        return find(PENNY_BUTTON);
    }

    /**
     * Replaces window.open with a recorder, so a submit that gets through validation can't open a
     * WhatsApp tab. The URLs it would have opened are kept for {@link #openedUrls()}.
     */
    public ContactForm captureWindowOpen() {
        ui.js("window.__opened = []; window.open = function (url) { window.__opened.push(String(url)); return null; };");
        return this;
    }

    @SuppressWarnings("unchecked")
    public List<String> openedUrls() {
        Object urls = ui.js("return window.__opened || [];");
        return (List<String>) urls;
    }

    /** All text-like inputs inside the form, visible or not (used to watch for a honeypot). */
    public List<WebElement> formTextInputs() {
        return form().findElements(By.cssSelector("input:not([type='radio']):not([type='checkbox']), textarea"));
    }
}
