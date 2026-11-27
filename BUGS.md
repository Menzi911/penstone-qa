# Site bugs

Bugs in https://penstone-concept.vercel.app/ found by this suite. Each entry gives steps, expected, actual and a
screenshot. Assertions are never weakened to hide a bug: a failing test stays failing until the site is fixed.

## Open

None. As of 28 November 2026, the full regression passes on Chrome, Firefox and Edge.

| Run (retries off) | Browser | Passed | Failed | Skipped |
| --- | --- | --- | --- | --- |
| Regression, run 1 | Chrome 157 | 109 | 0 | 1 |
| Regression, run 2 | Chrome 157 | 109 | 0 | 1 |
| Regression, run 3 | Chrome 157 | 109 | 0 | 1 |
| Regression | Edge 158 | 109 | 0 | 1 |
| Regression | Firefox | 107 of 108 | 0 | 1 |

The skip in every run is by design: the desktop header-CTA test skips itself at phone size, where that button
lives in the menu. The Firefox run came before the "no sideways scroll" check was added, so it has two fewer tests.

## Worth a look (not bugs)

| Observation | Detail |
| --- | --- |
| Loose phone validation | Any `0` + 9 digits is accepted as a WhatsApp number, including `000 000 0000`. Probably fine, but worth deciding whether that's intended. |
| Suggestion buttons send paid messages | Each of Penny's three suggestion buttons calls the paid chat API as soon as it is tapped. Bots or crawlers that click buttons would cost money. |

## Reporting a new bug

```
### <short title>
- Found by: <TestClass.method> (<browser>, <viewport>)
- Steps: 1. ... 2. ...
- Expected: ...
- Actual: ...
- Screenshot: docs/bugs/<file>.png (from target/screenshots or the Allure report)
```
