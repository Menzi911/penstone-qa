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

Counts are tests per run (a DataProvider row counts as one test). The regression suite runs 110 tests:
84 at desktop size and 26 again at 390x844.

| # | Brief area | Test class | Tests | What is checked | Groups |
| --- | --- | --- | --- | --- | --- |
| 1 | Smoke | `SmokeTest` | 4 | page answers HTTP 200; title and headline; no SEVERE console messages or uncaught JS exceptions while the page loads and every section is scrolled through; every main section visible; no sideways scrolling | smoke |
| 2 | Navigation | `NavigationTest` | 13 | header links match the site; each header link scrolls its section into place with its heading clear of the fixed header (DataProvider); header and footer logos return to the top; header CTA lands on the form; header CTA only shows between the hero and the form; every visible `#contact` link lands on the form; hero "See a day at work first"; skip link | regression |
| 3 | Services | `ServicesTest` | 7 | 3 parts with heading, 6 bullets and a note; parts visible; index link jumps to each part and marks it current (DataProvider); 6 catalogue rows with name, summary and bullets; each row expands and collapses | regression |
| 4 | Industries → A day at work | `DayAtWorkTest` | 6 | three businesses, Plumber first; each business (DataProvider) updates `aria-pressed`, the six moments, `aria-hidden` on the others, time-jump labels; a phone screen per moment; time jumps move the clock and mark the step current | regression |
| 5 | Client results → Hero, How it works, Team | `HeroTest`, `HowItWorksTest`, `TeamTest` | 5 | hero headline, CTAs and notification stack; steps 01-05 with heading and text, CTA; both team members with a role | regression |
| 6 | ROI calculator | n/a | | not on the site | |
| 7 | Pricing | n/a | | not on the site | |
| 8 | FAQ | `FaqTest` | 8 | the 7 questions match test data, all closed at first; each opens to a non-empty answer and closes (DataProvider) | regression |
| 9 | Contact form | `ContactFormTest` | 25 (+1 live) | empty submit: all four errors, `aria-invalid`, focus on the first invalid field, no thank-you panel; each required field enforced on its own (DataProvider); labels, `required`, `aria-describedby`; 7 invalid phone formats rejected and 6 valid ones accepted (DataProviders); spaces-only name rejected; errors clear when corrected; radio options and exclusivity; optional field; required fields accept input; no hidden inputs (honeypot watch). `validSubmitShowsThanksAndPrefilledWhatsApp` is in `submits-data` | regression, submits-data |
| 10 | Chat widget | `ChatWidgetTest` | 12 (+1 live) | each of 4 entry points opens the panel, sets `aria-expanded` on all openers, focuses Close, and the close button returns focus to the opener (DataProvider); each opener toggles the panel shut; Escape closes; dialog role, label, greeting, 3 suggestions, input placeholder and maxlength, Send button; typing works and an empty Send adds nothing; the live-chat guard blocks `/api/penny`. `liveMessageGetsAReply` is in `chat-live` | regression, chat-live |
| 11 | Links | `LinksTest` | 4 | every WhatsApp link targets `wa.me/27639954919` with `target=_blank` and `rel=noopener`; the printed number matches; every in-page `#anchor` has a target; no broken link, image, script, stylesheet or icon (HTTP < 400, images decoded) | regression |
| 12 | Responsive | `testng-regression.xml` "Mobile 390x844" block | 26 | `SmokeTest` + `NavigationTest` + `MobileMenuTest` (9: menu button replaces links, menu shows all links and the CTA, each link navigates and closes the menu, Escape and the button close it) | smoke, regression, mobile |
| 13 | Cross-browser | `testng-cross-browser.xml` | 3 x 3 | `SmokeTest` on Chrome, Firefox and Edge in parallel | smoke |

Expected content lives in `src/test/resources/testdata/site-content.json`, not in the tests.
