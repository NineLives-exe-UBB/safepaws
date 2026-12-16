# Test plan: rewards, boosts, tags and the public pages

Covers the features of the December iteration. The DEMO 1 and DEMO 2 scenarios stay in `testing.md`, which is still the reference for everything older; this file adds only what is new, plus the regression pass over the old flows.

Status: **ready** = can be run now, **waiting** = the feature is not on `main` yet, the scenario is written so it can run the moment it lands.

Written on 15 Dec 2026 against `main` at `d2d3a0b`.

## 1. What is on main

| Feature | Card | On `main` | Where |
|---|---|---|---|
| reward on a lost announcement | Crisan, boost and reward | yes | `V10`, `AnnouncementRequest`, the form, the badges |
| boost and its checkout | Patrick, demo payment and boost | yes | `POST /api/announcements/{id}/boost`, `/announcements/:id/boost` |
| the four demo cards | Patrick, demo payment service | yes | `V10`, `DemoPaymentService` |
| boost confirmation email | Crisan, reward, statistics and email | yes | `BoostService`, Mailpit |
| profile page | Victor, profile and notifications | yes | `/profile` |
| notifications page | Victor, profile and notifications | yes | `/notifications`, `/notifications/settings` |
| statistics endpoint | Crisan, reward, statistics and email | yes | `GET /api/stats` |
| About page | Vanessza, share, About and monetization | yes (PR 86, 87) | `/about`, live from `GET /api/stats` |
| share | Vanessza, share, About and monetization | yes (PR 86, 87) | Share button on active announcements |
| banners and `/support` | Vanessza, share, About and monetization | yes (PR 86, 87) | `/support`, the footer, the partner banners on wide screens |
| SafePaws Tag, personalization and prices | Antonia, profile endpoints and tag orders | yes (PR 86, 87) | `/tag`, prices and counties in the tag model |
| SafePaws Tag, checkout | Luca, reward and boost frontend with checkout | yes (PR 86, 87) | the tag checkout, card or cash on delivery |
| tag order confirmation email | Antonia | yes (PR 86, 87) | the order email, Mailpit |

PR 86 and PR 87 landed overnight on 16 Dec, so everything in the table is now on `main`: the About page, the Support page and the footer, the Share button, the partner banners, the SafePaws Tag page with its prices and the tag checkout. Sections G4, G5, H, I, J and K are no longer waiting; they are written but **not run yet**.

## 2. Setup

`docker compose up -d` brings up the database and Mailpit. Mailpit catches every email, nothing leaves the machine: inbox at `http://localhost:8025`, and it is emptied with the `Delete all` button, which is worth doing before each email scenario so there is no doubt which message is the new one.

Demo accounts: `ana@safepaws.dev`, `mihai@safepaws.dev`, `elena@safepaws.dev`, password `SafePaws1!`. Ana owns 8 announcements, Mihai 7, Elena 7.

The four demo cards, all with holder `SafePaws Demo` and CVC `123`:

| Card | Expiry | What it does |
|---|---|---|
| 4242 4242 4242 4242 | 12/30 | the payment goes through, balance 1000 lei |
| 4000 0000 0000 0002 | 12/30 | always declined by the bank |
| 4000 0000 0000 9995 | 12/30 | balance of 5 lei, so not enough for a boost |
| 4000 0000 0000 0069 | 12/25 | expired |

The balance of the first card really does go down, 9.99 lei for every boost, and it is not topped back up. About a hundred boosts empty it, and then it starts failing with `Insufficient funds` for no reason you can see in the page. `docker compose down -v` and a fresh start put it back to 1000.

Suites: `cd backend && ./mvnw clean verify` with Docker running, and `cd frontend && npm ci && npm run test:coverage`.

## 3. Scenarios

### A. Reward

A reward is a whole number of lei, from 1 to 10000, and only a LOST announcement can carry one. Owner: Crisan (backend), Victor (the form).

| ID | Scenario | Steps | Expected | Status |
|---|---|---|---|---|
| A1 | add a reward | post a LOST announcement with `reward` 200 | `201`, the details page shows the reward badge | ready |
| A2 | no reward | post a LOST announcement leaving the field empty | `201`, no reward badge anywhere | ready |
| A3 | a found animal has no reward | choose FOUND, then look at the form | the reward field is hidden or cleared, and nothing is sent | ready |
| A4 | a reward on a found animal, through the API | `POST /announcements` with `type: FOUND` and `reward: 200` | `400`, the announcement is not created | ready |
| A5 | the limits | 1 and 10000 | both accepted | ready |
| A6 | outside the limits | 0, then 10001 | `400` both times, the form refuses before sending | ready |
| A7 | not a whole number | `12.5`, then `abc`, then `-5` | refused in the form, and `400` if sent straight to the API | ready |
| A8 | the reward shows everywhere | an announcement with a reward | the badge is on the list card, in the map popup and on the details page, with the same value | ready |
| A9 | edit the reward | change 200 into 500, save | the new value everywhere, no second announcement created | ready |
| A10 | remove the reward | clear the field, save | the badge is gone, the announcement is otherwise unchanged | ready |

### B. Boost, the page

The boost costs 9.99 lei and lasts 7 days. Owner: Patrick (backend), Luca (page).

| ID | Scenario | Steps | Expected | Status |
|---|---|---|---|---|
| B1 | the page opens | on your own active announcement, press the boost button | `/announcements/:id/boost`, the page shows 9.99 lei and 7 days | ready |
| B2 | the four cards are listed | look at the checkout page | all four numbers are printed with what each one does | ready |
| B3 | a successful boost | pay with 4242 4242 4242 4242, 12/30, CVC 123, holder `SafePaws Demo` | the payment goes through, the announcement comes back boosted | ready |
| B4 | it is shown first | after B3, open the list | the boosted announcement is above the others, with its badge | ready |
| B5 | the end date | after B3, read the badge and the email | exactly 7 days after the payment, the same date in both | ready |
| B6 | boosting twice | boost an already boosted announcement | the 7 days start again from now, they are not added to what was left | ready |
| B7 | someone else's announcement | log in as Mihai, open `/announcements/:id/boost` for one of Ana's | `403`, and no boost button on her announcement in the first place | ready |
| B8 | a resolved announcement | mark one as resolved, then try to boost it | `400 Only active announcements can be boosted`, and the button is not offered | ready |
| B9 | an announcement that does not exist | `/announcements/99999/boost` | a clear message, not a blank page | ready |
| B10 | logged out | open the boost page without an account | sent to `/login` with `returnUrl`, and back to the boost page after logging in | ready |
| B11 | the card is not kept | after a successful boost, look at the page and at `payment` in the database | only the last four digits are stored, never the full number and never the CVC | ready |
| B12 | pressing pay twice | double click the pay button | one payment, one boost, 9.99 lei taken once | ready |

### C. The four demo cards

Owner: Patrick. Every message below comes from `DemoPaymentService`.

| ID | Scenario | Steps | Expected | Status |
|---|---|---|---|---|
| C1 | the card that works | 4242 4242 4242 4242, 12/30, 123 | paid, the balance of that card goes down by 9.99 | ready |
| C2 | the declined card | 4000 0000 0000 0002, 12/30, 123 | `402 The card was declined`, no boost, no money taken | ready |
| C3 | not enough money | 4000 0000 0000 9995, 12/30, 123 | `402 Insufficient funds`, no boost | ready |
| C4 | the expired card | 4000 0000 0000 0069, 12/25, 123 | `400 The card has expired`, no boost | ready |
| C5 | a card nobody knows | 1111 1111 1111 1111, any expiry, any CVC | `400 Card details are invalid` | ready |
| C6 | the right number, the wrong CVC | 4242 4242 4242 4242 with CVC 999 | `400 Card details are invalid`, the same message as C5, so the answer does not say which part was wrong | ready |
| C7 | the holder name is not checked | 4242 4242 4242 4242 with holder `Other Name` | the payment goes through. `3b5cba6` removed the check on purpose, any holder name is accepted, so this is no longer a refusal | ready |
| C8 | the holder in another case | holder `safepaws demo`, then `  SafePaws Demo  ` | both accepted, as is any other name since `3b5cba6` | ready |
| C9 | a card that is too short | 15 digits | the form refuses it before sending | ready |
| C10 | a CVC that is not three digits | 12, then 1234, then `abc` | refused in the form | ready |
| C11 | an impossible expiry | `13/30`, then `00/30` | refused in the form | ready |
| C12 | nothing changes after a refusal | after C2, C3 and C4, read the announcement and `payment` | not boosted, no row in `payment`, the balance unchanged | ready |

### D. Confirmation emails

Checked in Mailpit. Sender is `SafePaws <no-reply@safepaws.dev>`. Owner: Crisan.

| ID | Scenario | Steps | Expected | Status |
|---|---|---|---|---|
| D1 | a boost sends the boost email | empty Mailpit, boost with an email address filled in | exactly one message, subject `Your announcement is boosted until <date>` | ready |
| D2 | what the email says | open the message from D1 | the display name of the owner, the pet name, the end date, `9.99 lei`, the last four digits of the card and the time of the payment, all matching the announcement | ready |
| D3 | the link works | press the link in the email | the right announcement opens | ready |
| D4 | no address, no email | boost leaving the email field empty | the boost goes through and Mailpit stays empty | ready |
| D5 | a refused payment sends nothing | boost with the declined card and an email filled in | Mailpit stays empty, because the email is only sent after the payment is saved | ready |
| D6 | an invalid address | `ana@`, then `ana space@x.ro` | the form refuses it, nothing is sent | ready |
| D7 | an address that is too long | over 255 characters | `400`, no email | ready |
| D8 | the name is not broken by odd characters | an account whose display name holds `<`, `&` or `'` | the name shows correctly in the email, no stray markup | ready |
| D9 | a tag order sends only the order email | order a tag with an email address | one message, the order email, and no boost email | waiting |
| D10 | the order email adds up | open the message from D9 | the name, the shape, the colour, the quantity and the total are the ones from the order | waiting |

### E. Profile page

Owner: Victor (page), Antonia (endpoints).

| ID | Scenario | Steps | Expected | Status |
|---|---|---|---|---|
| E1 | the page opens | log in, go to `/profile` | the display name and the email of the account you are logged in as | ready |
| E2 | logged out | open `/profile` without an account | sent to `/login` with `returnUrl`, and back to the profile after logging in | ready |
| E3 | your own announcements | compare the page with the list filtered by your account | the same announcements, none of anyone else's | ready |
| E4 | an account with nothing | a freshly created account | an empty state that explains what to do, not a blank page or a spinner that never stops | ready |
| E5 | changing your details | change the display name and save | saved, and the new name appears in the header and on your announcements | waiting |
| E6 | a display name that is too long | 51 characters | refused in the form, and `400` if sent straight to the API | waiting |
| E7 | the phone number | save a wrong one, for example `0712`, then a right one | the wrong one is refused with a clear message, the right one is saved | waiting |

### F. Notifications page

Owner: Victor (page), Crisan (nearby notifications), Luca (in app).

| ID | Scenario | Steps | Expected | Status |
|---|---|---|---|---|
| F1 | the list | log in as an account that has notifications | the newest first, each saying what happened and about which announcement | ready |
| F2 | opening one | press a notification | the announcement it points at opens, even coming from another announcement page | ready |
| F3 | the unread count | look at the header, then read one | the count goes down by one and matches the number of unread ones in the list | ready |
| F4 | mark all as read | press the button | the count goes to zero and stays zero after a reload | ready |
| F5 | nothing yet | a new account | an empty state, not an error | ready |
| F6 | the settings | `/notifications/settings`, change the area and the radius | saved, and it survives a reload | ready |
| F7 | a radius that is not whole | `2.5` | `400 Radius must be a whole number of km` | ready |
| F8 | a new announcement nearby | post one inside the saved radius from another account | a notification arrives, and the one who posted it gets none | ready |
| F9 | a new announcement far away | post one outside the radius | no notification | ready |
| F10 | logged out | `/notifications` without an account | sent to `/login` and back | ready |

### G. Statistics and the About page

`GET /api/stats` counts resolved announcements, active lost, active found, sightings and accounts. Owner: Crisan (endpoint), Vanessza (page).

| ID | Scenario | Steps | Expected | Status |
|---|---|---|---|---|
| G1 | the endpoint answers | `GET /api/stats` with no account | `200` and the five counts, reading stays public | ready |
| G2 | the numbers are real | compare the five numbers with the database | each one matches | ready |
| G3 | they move | resolve an announcement, then call it again | resolved goes up by one, active lost goes down by one | ready |
| G4 | the About page shows them | open the About page | the same five numbers as the endpoint, with wording that says what each one is | waiting |
| G5 | the page with nothing | an empty database | zeros, not a blank page or `NaN` | waiting |

### H. Share

Owner: Vanessza. Everything here is waiting.

| ID | Scenario | Steps | Expected | Status |
|---|---|---|---|---|
| H1 | the button | open an announcement | a share button that is visible without an account | waiting |
| H2 | copying the link | press it | the link of that announcement is copied, and a confirmation is shown | waiting |
| H3 | the link opens | paste it in a new window where you are logged out | the right announcement opens | waiting |
| H4 | a resolved announcement | share one that is resolved | either it works and the page says it is resolved, or the button is not offered, but not a silent failure | waiting |
| H5 | on a phone | at 375px | the button is reachable and nothing overlaps | waiting |

### I. Banners and the support page

Owner: Vanessza. Everything here is waiting.

| ID | Scenario | Steps | Expected | Status |
|---|---|---|---|---|
| I1 | `/support` opens | go to `/support` | the support page, not the announcements list | waiting |
| I2 | a page that does not exist | `/suport`, misspelled | today every unknown address silently lands on the announcements list, because of the catch all route. Agree with Vanessza whether that stays or becomes a not found page | ready |
| I3 | the banner is shown | open the pages that carry one | the banner is there, with a working link to `/support` | waiting |
| I4 | the banner can be dismissed | close it, then reload | it stays closed, and closing it does not move the rest of the page | waiting |
| I5 | the banner does not cover anything | at 375px and at 1440px | no button or text underneath it is hidden | waiting |

### J. SafePaws Tag, personalization and prices

Owner: Antonia. The `tag_order` table is on `main` from `V10`, nothing else is, so everything here is waiting. The table allows shapes `ROUND`, `BONE`, `HEART`, colours `SILVER`, `GOLD`, `PINK`, `TURQUOISE`, a quantity from 1 to 5 and a pet name of at most 12 characters.

| ID | Scenario | Steps | Expected | Status |
|---|---|---|---|---|
| J1 | every shape | pick each of the three in turn | the preview changes and the price matches the price list | waiting |
| J2 | every colour | pick each of the four in turn | the preview changes and the price matches the price list | waiting |
| J3 | every combination has a price | all twelve shape and colour pairs | a price for each, none empty and none zero | waiting |
| J4 | the name on the tag | type a name | it appears in the preview as typed | waiting |
| J5 | a name that is too long | 13 characters | refused, the table only takes 12 | waiting |
| J6 | an empty name | leave it blank, or type only spaces | refused before sending | waiting |
| J7 | the quantity | 1, then 5 | both accepted, the subtotal is the unit price times the quantity | waiting |
| J8 | outside the quantity limits | 0, then 6 | refused | waiting |
| J9 | the total adds up | any order | total is subtotal plus shipping plus the cash on delivery fee, and the same number in the page, in the checkout and in the confirmation | waiting |

### K. SafePaws Tag, checkout

Owner: Luca (page), Antonia (endpoint). Everything here is waiting.

| ID | Scenario | Steps | Expected | Status |
|---|---|---|---|---|
| K1 | paying by card | the four demo cards in turn | the same four outcomes as in section C | waiting |
| K2 | cash on delivery | choose it | the fee is added, and no card details are asked for | waiting |
| K3 | the fee only applies to cash on delivery | pay by card | the fee is zero | waiting |
| K4 | the order number | place an order | `SP-2026-0001` and the next ones in order, never twice the same | waiting |
| K5 | a wrong phone number | `0712`, then `1234567890` | refused, the table only takes `07` and eight digits | waiting |
| K6 | a wrong postal code | five digits, then seven | refused, exactly six digits are needed | waiting |
| K7 | missing address fields | leave the city or the county empty | refused before sending | waiting |
| K8 | logged out | start an order without an account | sent to `/login` and back, and the shape, the colour and the name you chose are still there | waiting |
| K9 | a refused payment leaves nothing | pay with the declined card | no order saved, no email, nothing in `payment` | waiting |
| K10 | the card is not kept | after a successful order | only the last four digits in `payment` | waiting |

### L. Edge cases

| ID | Scenario | Steps | Expected | Status |
|---|---|---|---|---|
| L1 | a pet name that is too long | over the limit in the announcement form | refused with a message that says the limit | ready |
| L2 | a wrong phone number in the announcement form | `0712`, then letters | refused before sending | ready |
| L3 | someone else's announcement, editing | Mihai edits one of Ana's through the API | `403`, unchanged | ready |
| L4 | someone else's announcement, boosting | Mihai boosts one of Ana's | `403`, no money taken | ready |
| L5 | a resolved announcement, boosting | see B8 | `400` | ready |
| L6 | a resolved announcement, sharing | see H4 | waiting | waiting |
| L7 | every guarded page while logged out | `/announcements/new`, `/announcements/:id/edit`, `/announcements/:id/boost`, `/messages`, `/notifications`, `/notifications/settings`, `/profile` | each one goes to `/login` with `returnUrl` and comes back to the same page after logging in | ready |
| L8 | the choices survive the login | start a tag, get sent to the login, come back | shape, colour, name and quantity are as you left them | waiting |
| L9 | an expired session during a payment | let the token expire, then pay | sent to the login, no money taken, no half finished order | ready |

### M. Regression of the DEMO 2 flows

Run once on the final `main`, before the demo. The detailed steps are in `testing.md`, this is the short list.

| ID | Scenario | Expected | Status |
|---|---|---|---|
| M1 | register and log in | both work, the wrong password and the unknown email give the same message | ready |
| M2 | notifications within 5 km | a nearby announcement notifies, a far one does not | ready |
| M3 | messages | a conversation can be started, the message is saved as typed, the unread count is right | ready |
| M4 | sightings | `I saw it here` saves, with the photo and the place | ready |
| M5 | the trail | the sightings draw the trail on the map in the right order | ready |
| M6 | the poster | the PDF downloads and shows the right details | ready |
| M7 | active and resolved | the owner can switch, nobody else can | ready |
| M8 | only the owner can change | editing, the status, the photos, all three refused for another account | ready |

### N. Browsers and phone

Every feature is checked on Chrome and on Firefox, on the desktop and at 375px in DevTools.

| ID | Scenario | Expected | Status |
|---|---|---|---|
| N1 | the boost checkout on Firefox | the card field groups the digits the same way as on Chrome | ready |
| N2 | the boost checkout at 375px | one column, the pay button reachable without side scrolling | ready |
| N3 | the profile page at 375px | nothing cut, the header does not cover the content | ready |
| N4 | the notifications page at 375px | the rows wrap instead of scrolling sideways | ready |
| N5 | the console is clean | no errors or warnings on the boost, profile and notifications pages, in both browsers | ready |
| N6 | the About, support and tag pages | the same two browsers and the same two widths | waiting |

## 4. Final run

Run on the evening of 15 Dec 2026 on `main` at `d2d3a0b`, on a fresh database (`docker compose down -v`), Chrome, desktop width. API scenarios through `fetch` from the running app, emails read in Mailpit.

| Area | Result |
|---|---|
| A, reward | pass, A1 to A7 and A8. `rewardAllowed: Reward can only be set for lost announcements` on a FOUND one, `Reward must be between 1 and 10000 lei` outside the limits, `Reward must be a whole number` for 12.5 |
| B, boost | pass, B1 to B12. 9.99 lei and 7 days on the page, 7.000 days exactly in the answer, boosted announcements first in the list with their badge, 403 for another account, 400 on a resolved one, 404 on a missing one, 401 with no token |
| B6, boosting twice | pass, the 7 days start again from the new payment (20:35:42 became 20:36:21), they are not added |
| B12, double click | pass, two clicks sent exactly one request |
| C, the four demo cards | pass, C1 to C12. `The card was declined` 402, `Insufficient funds` 402, `The card has expired` 400, and `Card details are invalid` 400 for an unknown card, a wrong CVC and a wrong holder, the same message for all three |
| C8, holder in another case | pass, `  safepaws demo  ` is accepted |
| C9 to C11 | pass, the form refuses 15 digits, a 2 digit CVC and month 13, each with its own message, and sends nothing |
| D, emails | pass, D1 to D7. One message per boost, right subject, owner name, pet name, end date, 9.99 lei, card ending 4242, payment time and a working link. No email with the field empty, none after a declined payment |
| E, profile | E1 and E2 pass. E3 and E5 to E7 were blocked on the missing endpoints; `6417609` moved them to `/api/users/me` overnight, so they are now **to be run** |
| F, notifications | pass, F1, F3, F5, F6, F7, F10. `Radius must be a whole number of km` for 2.5 |
| G, statistics | pass, G1 to G3. Public with no account, the five counts match, resolving one moves reunited up by one and active lost down by one |
| E, profile, second run | pass. `6417609` and PR 86 fixed the path, so E1, E2, E3, E5 and E6 all pass now: renaming works, 51 characters gives `Display name must be between 2 and 50 characters`, an empty name is refused. E7 does not apply, the page has no phone field |
| H, share | pass. H1, H2 and H4. The button copies `http://localhost:4200/announcements/1` and says `Link copied.`, and it is not offered at all on a resolved announcement. On the desktop the button uses the share sheet of the system, which cannot be driven from here, so the menu was tested with the native share turned off; the native path is still to be checked by hand |
| I, banners and support | I1 and I3 pass, `/support` has its own page, the partner banners are on both sides on wide screens and the footer links to both. **I2 fails**, see the known issues |
| J, tag prices | pass. J1, J2, J3, J5, J7, J8, J9. The page prints the whole sum, `Base 29 lei · Heart +5 · Gold +8 = 42 lei × 3 = 126 lei`, and the API charges exactly that. 13 characters give `Pet name must be at most 12 characters`, quantity 0 and 6 give `Quantity must be between 1 and 5` |
| K, tag checkout | pass. K1 to K7, K9 and K10. The four demo cards behave as in section C, cash on delivery adds 5 lei and a card adds none, the order numbers run `SP-2026-0001`, `SP-2026-0002`, a wrong phone and a wrong postal code are refused with their own messages, a declined card saves no order, and only the last four digits are kept. K8 not run |
| D9, D10, the order email | pass. One message, `Order SP-2026-0001 confirmed – Mitzi's SafePaws Tag`, with the shape, the colour, the quantity, 29 lei a tag, 15 lei shipping, 44 lei total, the card ending in 4242 and the delivery address. No boost email alongside it |
| G4, About | pass. The page shows the same five numbers as `GET /api/stats` |
| L, M, N | partly: L3, L4, L5 and L7 pass through the API, M3 and M4 answer. The phone widths (N2 to N4) and Firefox (N1) are still to run |
| backend suite | pass. `./mvnw clean verify` on 16 Dec, 544 tests, 0 failures, 97% instructions and 85% branches in JaCoCo, every coverage check met |
| frontend suite | pass. `npm run test:coverage` on 16 Dec, 637 tests in 46 files, 0 failures, 98.13% statements, 97.99% lines, 94.61% branches, 97.96% functions. `npm run build` clean |
| coverage gate | both well above the 70% the team requires |
| weakest file | `pages/profile/profile.ts`, 85.71% statements and 75% functions, the lowest in the frontend. Not a failure, but it is the page that broke last night, so it is worth more tests |

## 5. Known issues

- **Fixed on 15 Dec: the app showed the internal text of the backend to the person.** `backendErrorMessage` in `frontend/src/app/shared/messages.ts` passed the backend `message` through for every status, so a `404` from a route that does not exist reached the screen: saving the display name showed `No static resource users/me.` and `My announcements` showed `No static resource users/me/announcements.`. The helper now trusts the message only for `400`, `401`, `402`, `403` and `409`, the statuses whose text the backend writes for the person, and falls back to the wording of the page for everything else. It is used in five places (profile, boost checkout, notifications, notification settings, the bell), so the leak was not only on the profile. Retested: the profile now says `Could not update your details.` and `Could not load your announcements.`, and a declined card still says `The card was declined.`, so the useful messages still come through. `messages.spec.ts` was added, it had no tests at all.
- The fix above is open as a pull request, it is not on `main` yet, so the leak is still there for anyone running `main` today.
- The endpoints the profile page calls were corrected to `/api/users/me` in `6417609` overnight, so the display name, the password change and the announcements list should now work. Not run yet.
- The 403 message is `You can only change your own announcements`, not the wording used before the service was renamed to `CurrentUserService`. `api.md` should be checked against it.
- An email longer than 255 characters is refused with `Email must be a valid email address`, not with the size message, because the format check fires first. Harmless, but the message does not say what is really wrong.
- **`/support` typed with one `p` silently shows the announcements list** (I2). Now that the real page exists this is visible: any mistyped address, `/suport`, `/abou`, anything, lands on the list instead of saying the page does not exist, because of the catch all route `{ path: '**', redirectTo: 'announcements' }`. Worth a not found page before the demo.
- The two new endpoints sit under `/api` (`POST /api/announcements/{id}/boost` and `GET /api/stats`) while every older one is at the root (`/announcements`, `/auth`, `/notifications`, `/photos`, `/conversations`). Nothing is broken, the frontend calls the right addresses, but `api.md` should say which prefix belongs to what, or they should be made the same before the demo.
- Every unknown address lands on the announcements list, because of the catch all route. Once `/support` and About exist, a mistyped address will quietly look like the list instead of saying the page does not exist (I2).
- The balance of the demo card that works really does go down and is never topped up, so after about a hundred boosts the tests start failing with `Insufficient funds`. `docker compose down -v` resets it.

## 6. Reporting bugs

Same as in `testing.md`: a Trello card with the steps, what was expected, what happened, a screenshot, and the member who wrote the feature as the assignee.
