package com.penstone.qa.tests;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;

import com.penstone.qa.base.BaseTest;
import com.penstone.qa.base.Groups;
import com.penstone.qa.components.ChatWidget;
import com.penstone.qa.components.ChatWidget.EntryPoint;
import com.penstone.qa.driver.DriverFactory;
import io.qameta.allure.Description;
import io.qameta.allure.Feature;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

/**
 * Penny, the AI chat. Opening, closing and the panel's UI only: no message is ever sent, because every
 * message (including the suggestion chips) is a paid API call. The one live test is in the excluded
 * {@code chat-live} group.
 */
@Feature("Chat widget")
public class ChatWidgetTest extends BaseTest {

    @DataProvider(name = "entryPoints")
    public Object[][] entryPoints() {
        return Arrays.stream(EntryPoint.values()).map(e -> new Object[] {e}).toArray(Object[][]::new);
    }

    @Test(groups = Groups.REGRESSION, dataProvider = "entryPoints")
    @Description("Each Penny button opens the panel, and the close button shuts it and returns focus")
    public void entryPointOpensAndCloseButtonCloses(EntryPoint entry) {
        ChatWidget chat = openHome().waitUntilSettled().chatWidget();
        assertThat(chat.isOpen()).as("closed at first").isFalse();
        assertThat(chat.openersExpanded()).containsOnly("false");

        chat.openFrom(entry);
        assertThat(chat.isOpen()).isTrue();
        assertThat(chat.openersExpanded()).as("aria-expanded on every opener").containsOnly("true");
        chat.waits().until("focus on the close button", d -> "Close Penny".equals(chat.focusedElementLabel()));

        chat.close();
        assertThat(chat.isOpen()).isFalse();
        assertThat(chat.openersExpanded()).containsOnly("false");
        WebElement opener = chat.entryPoint(entry);
        chat.waits().until("focus back on the " + entry,
                d -> (Boolean) chat.ui().js("return document.activeElement === arguments[0];", opener));
    }

    @Test(groups = Groups.REGRESSION, dataProvider = "entryPoints")
    @Description("Pressing the same Penny button again closes the panel")
    public void entryPointTogglesPanelShut(EntryPoint entry) {
        ChatWidget chat = openHome().waitUntilSettled().chatWidget();
        chat.openFrom(entry);
        chat.toggleWith(entry);
        chat.waitClosed();
        assertThat(chat.openersExpanded()).containsOnly("false");
    }

    @Test(groups = Groups.REGRESSION)
    @Description("Escape closes the panel")
    public void escapeClosesPanel() {
        ChatWidget chat = openHome().waitUntilSettled().chatWidget();
        chat.openFrom(EntryPoint.HERO);
        chat.closeWithEscape();
        assertThat(chat.isOpen()).isFalse();
    }

    @Test(groups = Groups.REGRESSION)
    @Description("The panel is a labelled dialog with a greeting, suggestions, a message box and a Send button")
    public void panelHasGreetingInputAndSend() {
        ChatWidget chat = openHome().waitUntilSettled().chatWidget();
        chat.openFrom(EntryPoint.LAUNCHER);

        assertThat(chat.panel().getDomAttribute("role")).isEqualTo("dialog");
        assertThat(chat.panelLabel()).isEqualTo(CONTENT.chat().panelLabel());
        assertThat(chat.greeting()).isNotBlank();
        assertThat(chat.chipCount()).as("suggestion chips (never clicked: each one is a paid message)")
                .isEqualTo(CONTENT.chat().chipCount());

        WebElement input = chat.input();
        assertThat(input.isDisplayed()).isTrue();
        assertThat(input.isEnabled()).isTrue();
        assertThat(input.getDomAttribute("placeholder")).isEqualTo(CONTENT.chat().placeholder());
        assertThat(input.getDomAttribute("maxlength")).isEqualTo(String.valueOf(CONTENT.chat().maxLength()));
        assertThat(driver().findElement(By.cssSelector("label[for='penny-input']")).getDomProperty("textContent"))
                .isEqualTo("Message Penny");

        assertThat(chat.sendButton().isDisplayed()).isTrue();
        assertThat(chat.sendButton().getDomAttribute("aria-label")).isEqualTo("Send");
    }

    @Test(groups = Groups.REGRESSION)
    @Description("The message box takes typing, and Send with an empty box sends nothing")
    public void inputTakesTextAndEmptySendDoesNothing() {
        ChatWidget chat = openHome().waitUntilSettled().chatWidget();
        chat.openFrom(EntryPoint.LAUNCHER);
        int rowsBefore = chat.logRowCount();

        chat.ui().type(chat.input(), "typed, not sent");
        assertThat(chat.input().getDomProperty("value")).isEqualTo("typed, not sent");

        chat.pressSendEmpty();
        assertThat(chat.logRowCount()).as("no message added").isEqualTo(rowsBefore);
        assertThat(chat.chipCount()).as("suggestions still offered").isEqualTo(CONTENT.chat().chipCount());
        assertThat(session().blockedRequests()).as("no request to the chat API").isEmpty();
    }

    @Test(groups = Groups.REGRESSION)
    @Description("Safety net check: with the live guard on, a request to the chat API never leaves the browser")
    public void liveChatGuardBlocksApiRequests() {
        openHome();
        // A GET (not the POST the chat uses), so even without the guard this could not start a paid reply.
        // Fired in the background: ChromeDriver handles one command at a time, so a script that waited for
        // the fetch would hold up the guard's own "fail this request" command.
        home().ui().js("""
                window.__guardProbe = 'pending';
                fetch('/api/penny', {method: 'GET'})
                    .then(r => { window.__guardProbe = 'status ' + r.status; },
                          e => { window.__guardProbe = 'failed: ' + e.name; });
                """);
        String outcome = home().waits().until("probe request to settle", d -> {
            Object v = home().ui().js("return window.__guardProbe;");
            return "pending".equals(v) ? null : String.valueOf(v);
        });
        assertThat(outcome).as("fetch outcome").startsWith("failed");
        home().waits().until("guard to record the blocked request", d -> !session().blockedRequests().isEmpty());
        assertThat(session().blockedRequests()).allSatisfy(u -> assertThat(u).contains(DriverFactory.LIVE_CHAT_PATH));
    }

    @Test(groups = {Groups.REGRESSION, Groups.CHAT_LIVE})
    @Description("LIVE, costs money: Penny answers a real question. Excluded by default.")
    public void liveMessageGetsAReply() {
        ChatWidget chat = openHome().waitUntilSettled().chatWidget();
        chat.openFrom(EntryPoint.LAUNCHER);
        int rowsBefore = chat.logRowCount();

        chat.sendLiveMessage("Hi Penny, what does the free audit cover? (automated test)");
        chat.waits().until("Penny's reply", d -> chat.logRowCount() >= rowsBefore + 2
                && driver().findElements(By.cssSelector("[data-penny-log] .is-typing")).isEmpty());
        String reply = driver().findElements(By.cssSelector("[data-penny-log] .penny__text")).stream()
                .reduce((a, b) -> b).map(WebElement::getText).orElse("");
        assertThat(reply).isNotBlank();
        assertThat(driver().findElements(By.cssSelector("[data-penny-log] .penny__row--error"))).isEmpty();
    }
}
