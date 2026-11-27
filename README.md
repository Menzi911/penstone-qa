# Penstone QA

End-to-end UI tests for **https://penstone-concept.vercel.app/**, built with Selenium 4 + Java 21 + TestNG,
reported with Allure and run on GitHub Actions.

- [TEST_PLAN.md](TEST_PLAN.md): the real locators, what each test class covers, and where the original brief
  differs from the site
- [BUGS.md](BUGS.md): site bugs found by the suite

## Prerequisites

- **JDK 21 or newer.** Nothing else: the Maven wrapper (`mvnw`) downloads Maven 3.10.2.
- **Chrome, Firefox and/or Edge** installed. Selenium Manager (built into Selenium) downloads the matching driver,
  so there is no WebDriverManager and no driver to install.
- Internet access: the tests run against the live site.

## Running locally

On Windows use `mvnw.cmd` (or `.\mvnw` in PowerShell) instead of `./mvnw`.

```bash
./mvnw clean test -Psmoke            # smoke suite, headless Chrome (~1 min)
./mvnw clean test -Pregression       # full regression: desktop + phone-size blocks (~8 min)
./mvnw clean test -Pcross-browser    # smoke on Chrome, Firefox and Edge at once
./mvnw clean test                    # same as -Pregression
```

Every setting in `src/test/resources/config.properties` can be overridden with `-D` (or an environment
variable in upper snake case, e.g. `BASE_URL`):

```bash
./mvnw test -Psmoke -Dbrowser=firefox                 # chrome | firefox | edge
./mvnw test -Psmoke -Dheadless=false                  # watch the browser
./mvnw test -Psmoke -DbaseUrl=https://my-preview.vercel.app/
./mvnw test -Psmoke -Dviewport=mobile                 # desktop (1440x900) | mobile (390x844) | 1280x720
./mvnw test -Pregression -DretryCount=0               # no retries (used for the stability runs)
./mvnw test -Psmoke -Dtimeout=20                      # explicit-wait timeout, seconds
```

Single class or single test (this bypasses the suite XML; live tests still skip unless enabled):

```bash
./mvnw test -Dtest=FaqTest
./mvnw test -Dtest='ContactFormTest#invalidPhoneIsRejected'
./mvnw test -Dtest=MobileMenuTest -Dviewport=mobile
```

### Live tests (off by default)

Two groups touch the live site in ways the default suites never do:

| Group | Test | What it does |
| --- | --- | --- |
| `submits-data` | `ContactFormTest.validSubmitShowsThanksAndPrefilledWhatsApp` | Completes the contact form. On this site that sends nothing to a server: it opens WhatsApp with the details typed in. The test also captures `window.open`, so no WhatsApp tab opens. |
| `chat-live` | `ChatWidgetTest.liveMessageGetsAReply` | Sends **one real message** to Penny. **This costs money per message.** |

They are excluded from every suite and also skipped by a guard in `BaseTest` unless `allowLive=true`.
To run them, on purpose:

```bash
./mvnw clean test -Plive
```

While `allowLive` is false, the framework also **fails any request to `/api/penny` inside the browser** (WebDriver
BiDi network interception, Chrome, Edge and Firefox). So even a mistaken click on one of Penny's suggestion
chips can't reach the paid API. `ChatWidgetTest.liveChatGuardBlocksApiRequests` checks that this guard works.

## Viewing the report

Each run writes Allure results to `target/allure-results`. Failed tests carry a screenshot, the page source,
the URL and the browser console log.

```bash
./mvnw allure:serve     # builds the report and opens it in a browser
./mvnw allure:report    # writes it to target/site/allure-maven-plugin
```

Other output:

- `target/screenshots/`: a PNG for every failed attempt
- `target/logs/test-run.log`: one `[PASS]` / `[FAIL]` / `[RETRIED]` / `[SKIP]` line per test
- `target/surefire-reports/`: TestNG and JUnit XML

## CI/CD (GitHub Actions)

| Workflow | When | What |
| --- | --- | --- |
| [`ci.yml`](.github/workflows/ci.yml) | every push and pull request | build, then smoke on headless Chrome; fails on any test failure |
| [`regression.yml`](.github/workflows/regression.yml) | nightly 01:00 UTC, and manually | regression on Chrome, Firefox and Edge (matrix, one browser at a time). Manual inputs: `browser`, `suite`, `baseUrl` |
| [`post-deploy.yml`](.github/workflows/post-deploy.yml) | Vercel `deployment_status` (success, Production), `repository_dispatch` (`site-deployed`), or manually | smoke against the deployed URL |

Every workflow:

- prints a pass/fail summary (with failed and flaky tests) on the run page
- uploads `allure-results`, `surefire-reports`, `screenshots` and `logs` as an artifact (kept 14 days)
- publishes the Allure HTML report, with trend history, to GitHub Pages: `https://<owner>.github.io/<repo>/smoke/`,
  `.../regression/chrome/`, `.../regression/firefox/`, `.../regression/edge/`, `.../post-deploy/`.
  Reports are published from `main` only, never from pull requests.

**One-time setup:** after the first run on `main` has created the `gh-pages` branch, enable Pages in
*Settings → Pages → Build and deployment → Deploy from a branch → `gh-pages` / root*. Pages on a private
repository needs a paid GitHub plan.

### Post-deploy checks

Vercel sends `deployment_status` events to the repository its project is connected to: the **site's**
repository, not this one. To have every site deploy checked here, add this workflow to the site's repository.
It needs a secret `QA_DISPATCH_TOKEN`: a fine-grained token with *Contents: read and write* on this repository.

```yaml
# .github/workflows/notify-qa.yml in the site repository
name: Notify QA
on: deployment_status
jobs:
  notify:
    if: github.event.deployment_status.state == 'success' && github.event.deployment.environment == 'Production'
    runs-on: ubuntu-latest
    steps:
      - env:
          GH_TOKEN: ${{ secrets.QA_DISPATCH_TOKEN }}
          URL: ${{ github.event.deployment_status.environment_url }}
        run: |
          gh api repos/<owner>/<this-repo>/dispatches \
            -f event_type=site-deployed -f "client_payload[url]=$URL"
```

If the site's Vercel project is ever connected to this repository instead, the `deployment_status` trigger in
`post-deploy.yml` picks deploys up directly.

## Project layout

```
src/main/java/com/penstone/qa/
  config/       Config (properties + -D + env), Viewport
  driver/       DriverFactory (ThreadLocal session per test), BrowserSession, console capture, live-chat guard
  pages/        BasePage, HomePage (the one page, built from components)
  components/   Header, Hero, DayAtWork, Services, HowItWorks, Team, Faq, ContactForm, ChatWidget, Footer
  utils/        Waits (explicit waits only), Ui (actions), LinkChecker (HTTP), JsonData
src/test/java/com/penstone/qa/
  base/         BaseTest, Groups
  data/         SiteContent (typed view of testdata/site-content.json)
  listeners/    TestListener (logging + Allure evidence), RetryAnalyzer, RetryTransformer
  tests/        one class per area (see TEST_PLAN.md)
src/test/resources/
  config.properties, logback-test.xml
  testng-smoke.xml, testng-regression.xml, testng-cross-browser.xml, testng-live.xml
  testdata/site-content.json
.github/
  workflows/    ci.yml, regression.yml, post-deploy.yml
  actions/      allure-publish (report with history to gh-pages)
  scripts/      test_summary.py (job summary)
```

## Adding a test

1. **Locator or behaviour of a section?** Add it to that section's component in `components/`. Prefer
   `id`, `data-*` and ARIA attributes; don't use XPath for layout. Components read text with
   `textContent`, so animations that haven't finished don't hide text.
2. **Expected copy or data?** Put it in `testdata/site-content.json` and the matching record in
   `SiteContent`. Tests shouldn't hard-code site copy.
3. **The test:** a method in the area's class under `tests/` (or a new class extending `BaseTest`). Start with
   `openHome()`, which starts the browser and opens the page.
   ```java
   @Test(groups = Groups.REGRESSION)
   @Description("What a visitor would notice if this broke")
   public void somethingWorks() {
       Faq faq = openHome().faq();
       faq.open(0);
       assertThat(faq.visibleAnswer(0)).isNotBlank();
   }
   ```
4. **Groups:** `regression`, plus `smoke` if it's critical and fast. `mobile` if it needs a phone-size
   viewport. Anything that submits data or calls the chat API goes in `submits-data` / `chat-live`.
5. **Data-driven:** add a `@DataProvider` that reads from `CONTENT`.
6. Waits: use `Waits` / `waits().until(...)`. No `Thread.sleep`, no implicit waits.

## Design notes

- **One browser per test**, closed after it. Tests run in parallel, 3 threads at most (live site).
- **Reduced motion.** Browsers run with `prefers-reduced-motion: reduce` by default. The site then scrolls
  instantly and skips Penny's animated tip bubbles, which would otherwise cover buttons at random times.
  `-DreducedMotion=false` turns this off.
- **The header fades out while scrolling down** and comes back when scrolling up. `Header.reveal()` scrolls up a
  little, as a visitor would, and waits for the site's next animation frame. The header CTA only appears between
  the hero and the form; `NavigationTest.headerCtaOnlyShowsBetweenHeroAndForm` checks that.
- **Phone size:** Chrome and Edge use device emulation (390x844, touch, mobile user agent), because desktop
  Chrome on Windows can't make a window that narrow. Firefox gets a 390px-wide window.
- **Retries:** one retry per failed test (`retryCount=1`). Live tests are never retried. The job summary lists
  tests that only passed on retry as flaky.
- **Console errors** are captured over WebDriver BiDi (console entries and uncaught exceptions), in all three browsers.

## Known limitations

- **Brief vs site.** The brief's ROI calculator, pricing tiers, industries, client results, email field and
  "Request a demo" link don't exist on penstone-concept; see TEST_PLAN.md for what is tested instead.
- **No honeypot.** The form has none, so there is nothing to keep empty.
  `ContactFormTest.formHasNoHiddenTextInputs` fails if a hidden input appears, as a reminder to update the tests.
- **Animations aren't tested** (reduced motion). The pinned, scroll-driven "day" timeline is tested through its
  business switch and time-jump buttons, not by scrolling through it.
- **Penny's status line** ("Online now" / "Online, even at 23:46") depends on the clock and isn't asserted.
- **Copy changes** need `site-content.json` updated: the content tests compare exact text.
- **Surefire is pinned to 3.5.6.** Surefire 3.6+ runs TestNG through the JUnit Platform and can no longer
  read TestNG suite XML files, which the suites rely on.
- **Edge and Firefox on CI** come from the GitHub-hosted Ubuntu image; if a browser is missing there,
  Selenium Manager downloads one.
- Allure Java 3.x writes results; the HTML report is built with Allure commandline 2.46.2.
