# Test plan: penstone-concept.vercel.app

Target: https://penstone-concept.vercel.app/ (a static one-page site: `index.html`, `js/main.js`, `js/penny.js`).
Discovery was done against the live DOM on 2026-11-27. Every locator below is real.

## 1. What the site actually contains

| Section | Root locator | Key elements |
| --- | --- | --- |
| Header | `header[data-nav]` | logo `a[aria-label='Penstone, back to top']`, links `nav[data-nav-links] a`, CTA `a[data-nav-cta]`, mobile toggle `button[data-menu-toggle]` (`aria-expanded`, label `[data-menu-label]`), mobile menu `#menu[data-menu]` (`inert` when closed) |
| Hero | `section#top` | `h1`, CTAs `a[href='#contact']`, `a[href='#day']`, Penny toggle `button[data-penny-toggle]`, notification stack `ul[data-nstack] li` |
| A day at work | `section#day` | business switch `[data-biz-switch] button[data-biz-pick]` (`aria-pressed`), moments `article[data-moment][data-biz][data-time]` (`aria-hidden`), time jumps `button[data-jump]` (`aria-label`, `aria-current='step'`), clock `[data-digit]`, phone screens `[data-screen][data-biz]` |
| Services | `section#services` | index `a[data-svc-link]`, three parts `article#find`, `#answer`, `#care` (`[data-svc]`, `h3`, `ul[data-ticks] li`), catalogue `#all details` (6 rows, `summary` + `ul li`) |
| How it works | `section#how` | plan `[data-plan]`, steps `li[data-step]` (number `span`, `h3`, `p`), CTA `a[href='#contact']` |
| Team | `section#team` | `[data-signs] > div` (name `p:first-child`, role `p:last-child`) |
| FAQ | `section#faq` | `[data-faq] details` (`summary`, answer `div p`), Penny toggle `button[data-penny-toggle]` |
| Contact | `section#contact` | form `form[data-audit-form]` (`novalidate`, JS validation): `#f-name`, `#f-business`, `#f-phone`, radios `input[name='need']`, `#f-more`, `button[type='submit']`; errors `#f-name-err`, `#f-business-err`, `#f-phone-err`, `#f-need-err`; success panel `[data-audit-done]`; WhatsApp `a[href^='https://wa.me/']` |
| Penny chat | `[data-penny-float]` | launcher `button[data-penny-launch]`, panel `#penny[role='dialog']` (`hidden` when closed), close `button[data-penny-close]`, input `#penny-input`, send `button.penny__send`, suggestion chips `button.penny__chip`, tip bubble `[data-penny-bubble]` |
| Footer | `footer` | logo `a[href='#top']`, `.footer__copy` |

There are no `data-testid` attributes. Locators use ids, `data-*` hooks and ARIA attributes first.
Classes are used only where nothing better exists: `.penny__send`, `.penny__chip`, `.footer__copy`.

## 2. Where the brief differs from the site

The brief's coverage list was written for a different Penstone site (https://penstone.vercel.app).
We agreed to test penstone-concept as given and follow the site:

| Brief item | On penstone-concept | What we test instead |
| --- | --- | --- |
| Header links: Services, Client results, Pricing, FAQ, Contact us, Request a demo | A day at work, Services, How it works, Team, FAQ, plus the "Book a free audit" CTA | The real links |
| Services: six cards numbered 01-06 | Three service parts with 6 bullets each, plus a 6-row "Everything we can set up" list. The only numbered list is How it works (01-05). | The 3 parts and the 6 rows (heading + bullets); the 01-05 numbering in How it works |
| Industries: selector updates the feature list and audit CTA text | "A day at work" switcher: Plumber / Salon / Security | Each business updates moments, time jumps, phone screens and `aria-pressed` |
| Client results (3 clients, disclaimer) | Not on the site | Not tested. Team section covered instead. |
| ROI calculator | Not on the site | Not tested |
| Pricing tiers + currency toggle | Not on the site | Not tested. The DataProvider requirement is met by the business switcher, phone-format and navigation tests. |
| FAQ: eight questions | Seven questions | Seven, from test data |
| Contact form: Name + Email required, invalid emails | No email field. Required: Name, Business name, WhatsApp number, "What would help most?" | All four required fields; invalid and valid SA phone formats |
| Contact form: dropdowns | One radio group (Website / Assistant / Both / Not sure yet) | The radio options |
| Honeypot | None in the form | Nothing to assert (see README) |
| Successful submit "sends data" | The form posts nothing. A valid submit opens WhatsApp with the details typed in. Nothing reaches Penstone unless the visitor taps send in WhatsApp. | Still kept in the excluded `submits-data` group, with `window.open` stubbed |
| Chat: "launcher opens/closes from each entry point" | 4 entry points: floating launcher, hero "Chat with Penny", FAQ "Ask Penny your question", contact "Or ask Penny" | All four |

Chat safety: the suggestion chips in the Penny panel **also send a paid message**, so tests never click them.
On Chrome and Edge the framework also blocks `*/api/penny*` at the network layer unless the live guard is switched on.

## 3. Groups

| Group | Meaning | Runs by default |
| --- | --- | --- |
| `smoke` | Fast health check, used by CI and post-deploy | yes |
| `regression` | Full functional coverage | yes (regression suite) |
| `mobile` | Needs a phone-sized viewport (mobile menu) | yes, in the mobile block of the regression suite |
| `submits-data` | Completes the contact form | **no** (excluded and guarded) |
| `chat-live` | Sends a real message to Penny (costs money) | **no** (excluded and guarded) |

## 4. Coverage map

| # | Brief area | Test class | Tests | Groups |
| --- | --- | --- | --- | --- |
| 1 | Smoke | `SmokeTest` | page loads with HTTP 200 content, title, no SEVERE console errors / JS exceptions, every main section visible | smoke |
| 2 | Navigation | `NavigationTest` | each header link scrolls its section into view (DataProvider); skip link; header logo and footer logo return to top; every `#contact` CTA lands on the form | regression |
| 3 | Services | `ServicesTest` | 3 parts with heading + 6 bullets; index links jump to each part; 6 catalogue rows with heading, summary and bullets, each expands and collapses | regression |
| 4 | Industries → A day at work | `DayAtWorkTest` | default is Plumber; each business (DataProvider) updates `aria-pressed`, visible moments, time-jump labels; a time jump moves the clock and marks the step current | regression |
| 5 | Client results → Team, Hero, How it works | `HeroTest`, `HowItWorksTest`, `TeamTest` | hero headline and CTAs, notification stack; 5 steps numbered 01-05 with heading and text; 2 team members with name and role | regression |
| 6 | ROI calculator | n/a | not on site | |
| 7 | Pricing | n/a | not on site | |
| 8 | FAQ | `FaqTest` | 7 questions match test data; each expands with non-empty answer and collapses | regression |
| 9 | Contact form | `ContactFormTest` | empty submit shows all four errors and sets `aria-invalid`; each required field alone; invalid phones (DataProvider); valid phones accepted; errors clear on input; radio options; optional field accepts input; focus moves to first invalid field. `validSubmitShowsThanks` in `submits-data` | regression, submits-data |
| 10 | Chat widget | `ChatWidgetTest` | each of 4 entry points opens the panel, sets `aria-expanded`, and closes it (close button, same opener, Escape); input, placeholder, maxlength, send button present; empty send adds nothing. `liveMessageGetsReply` in `chat-live` | regression, chat-live |
| 11 | Links | `LinksTest` | every WhatsApp link targets `wa.me/27639954919` with `target=_blank` and `rel=noopener`; displayed number matches; every in-page `#anchor` has a target; HTTP check of every link, image, script and stylesheet | regression |
| 12 | Responsive | `testng-regression.xml` mobile block (390x844) | `SmokeTest` + `NavigationTest` + `MobileMenuTest` (toggle, label, links navigate and close the menu, Escape closes) | smoke, regression, mobile |
| 13 | Cross-browser | `testng-cross-browser.xml` | `SmokeTest` on Chrome, Firefox and Edge in parallel | smoke |

Expected content lives in `src/test/resources/testdata/site-content.json`, not in the tests.
