# Frontend

This folder contains the frontend of SafePaws, built with Angular.

It handles the user interface: accounts and the profile, posting and editing announcements (with an optional reward), viewing them in a list, on the map and on their own page, marking them as resolved, boosting and sharing them, messages between users, notifications for new announcements nearby, "I saw it here" sightings, downloading the printable posters that the backend generates, ordering a SafePaws Tag, and the About and Support pages.

## How to run

### Requirements

- Node.js 22.22.3+ or 24.15.0+ (the versions Angular 22 supports) and npm

### Steps

1. Go to the frontend folder and install the dependencies:

   ```bash
   cd frontend
   npm install
   ```

2. Start the development server:

   ```bash
   npm start
   ```

3. Open http://localhost:4200 in the browser.

The pages need the backend running on port 8080 (see `backend/README.md`: copy `.env.example` to `.env`, run `docker compose up -d`, then `./mvnw spring-boot:run` in `backend/`). It comes with test announcements, so the list is not empty. Without the backend, the list page shows "Could not load the announcements. Please try again later."

The backend URL is set in `src/environments/environment.ts` (and `environment.development.ts` for `npm start`): port 8080 on the same host the page was opened from, so `http://localhost:8080` on the laptop.

### Opening the app from a phone

Start the development server so other devices on the same Wi-Fi can reach it:

```bash
npm start -- --host 0.0.0.0
```

Then open `http://<laptop IP>:4200` on the phone. The backend also needs the laptop IP in `.env` (`CORS_ALLOWED_ORIGINS` and `FRONTEND_URL`); the steps are in `docs/usage-guide.md`. Browsers only give the location on HTTPS or `localhost`, so "Closest first" and the radius filter only work on the laptop.

### Pages

| Route                                   | Page                                                                             |
| --------------------------------------- | -------------------------------------------------------------------------------- |
| `/announcements`                        | List of announcements (`/` goes here)                                            |
| `/announcements/new`                    | Form for posting a pet (logged in)                                               |
| `/announcements/:id`                    | Details of one announcement                                                      |
| `/announcements/:id/edit`               | The same form, to edit an announcement (logged in, owner only)                   |
| `/announcements/:id/boost`              | Boost checkout: 9.99 lei for 7 days, with the demo cards (logged in, owner only) |
| `/map`                                  | Map with a pin for each announcement                                             |
| `/login`, `/register`                   | Log in and create an account (only when logged out)                              |
| `/profile`                              | My profile: display name, password and my announcements (logged in)              |
| `/messages`                             | My conversations (logged in)                                                     |
| `/messages/:announcementId/:withUserId` | One conversation about an announcement, with one user (logged in)                |
| `/notifications`                        | All my notifications, with the All / Unread filter (logged in)                   |
| `/notifications/settings`               | The area to get notifications for (logged in)                                    |
| `/about`                                | About SafePaws, with the numbers from `GET /stats`                               |
| `/support`                              | Support our platform: the demo donation form and a link to the tag               |
| `/tag`                                  | SafePaws Tag: choose the name, shape, color and quantity                         |
| `/tag/checkout`                         | Delivery and payment for the tag, card or cash on delivery (logged in)           |
| any other address                       | Not-found page (`This page does not exist`)                                      |

"Logged in" pages use `loggedInGuard`, which sends a guest to `/login?returnUrl=<the page>`. `/login` and `/register` use `guestGuard`, which sends a logged-in user to `/announcements` (both in `services/auth.guards.ts`).

### Tests and coverage

```bash
npm test                # run the tests in watch mode
npm run test:coverage   # run the tests once, with the coverage report
npm run format          # format src with Prettier
npm run format:check    # check the formatting without changing anything
```

`npm run test:coverage` fails if the coverage is under 70% (statements, branches, functions or lines). The report includes every file in `src/app` (except the tests, the test helpers in `testing/` and `app.config.ts`), so a page without tests shows up with 0% instead of being left out. It is printed in the terminal, and the detailed version is in `coverage/index.html`.

### Build

```bash
npm run build
```

The result is in `dist/frontend`.

## Details page

`/announcements/:id` shows one announcement. It opens from a card in the list (the whole card is clickable), from "View details" on a map pin, from the QR code on a poster, and after posting the form.

- **Gallery:** the main photo first, shown whole (portrait and landscape photos are not cropped), and the other photos as thumbnails.
- **Details:** only the fields that are filled in, the contact with a `tel:` link (when there is a phone), a small map with the pin, and "Download poster".
- **Back:** "← Back to announcements" opens the list with the last filters (`LastFilters`, see Map page).
- **Owner:** when `ownerId` is the logged-in user, the page shows "Boost for 7 days · 9.99 lei" (or "Boosted until <date>" while a boost is running, `isBoosted` in `models/boost.model.ts`), "Edit" (to `/announcements/:id/edit`) and "Mark as resolved" / "Mark as active", which call `PATCH /announcements/{id}/status` and show the announcement that the backend returns. Everyone else sees "Send a message", which opens `/messages/:id/:ownerId`; a guest is sent to the login page by `loggedInGuard` and comes back to the conversation after logging in.
- **Sightings (lost pets only):** `SightingService` loads `GET /announcements/{id}/sightings`. The map shows the place where the pet was lost and every sighting (`SIGHTING` pins), joined by the `trail` line in the order it was seen. On an active lost pet, a logged-in user clicks the map to open the "I saw it here" form (a `DRAFT` pin, the date and time, an optional note); a guest gets an "I saw it here" link to `/login` with a `returnUrl`. A sighting's popup has "Delete" for its reporter and for the owner.
- **Edit page:** the same form, filled in with the announcement. "Save changes" stays disabled until a field changes (`hasChanges`, which compares the form with the value it was loaded with), and "Cancel" goes back to the announcement without saving.
- **Not found:** an id that is not a positive whole number, or a 404 from the backend, shows "Announcement not found" with a link back to the list.

## Map page

`/map` shows a pin for each announcement that matches the filters, red for LOST and green for FOUND. It uses the same filter bar as the list, so both pages show the same results for the same filters (`/map?species=CAT` works like `/announcements?species=CAT`).

- **Start:** if the browser location is allowed, the map is centered on the user. If it is refused, it zooms so that all the pins fit on the screen.
- **Popup:** clicking a pin shows the main photo, the pet name (or the species), the area, the date and a "View details" link to `/announcements/:id`.
- **No position:** announcements without coordinates cannot get a pin, and the page says how many there are.
- **Shared code:** `AnnouncementSearch` (`services/announcement-search.ts`) reads the filters from the URL, asks for the location and loads the announcements. Each page that shows announcements provides its own instance, and it saves the last filters in `LastFilters` (`services/last-filters.ts`, one for the whole app) for the back link of the details page. `<app-search-status>` shows the same loading, error and empty messages on both pages.
- **No sort:** the map page passes `[showSort]="false"` to the filter bar, because the order does not matter on a map.

## Filters

The list page has a filter bar (`<app-filter-bar>`, in `components/filter-bar`) that other pages, like the map page, can reuse:

```html
<app-filter-bar
  [filters]="filters"
  [locationStatus]="locationStatus"
  [showSort]="true"
  (filtersChange)="onFiltersChange($event)"
/>
```

- **Filters:** type, species and status (dropdowns), color, breed and area (text), radius and sort. `showSort` (default `true`) hides the sort dropdown. The text fields wait 300 ms after the user stops typing.
- **Defaults:** the same as the backend. Without any filter it returns only active announcements, newest event first, so the status dropdown starts on "Active" and has no "Any" option.
- **In the URL:** only the values that are not the default, for example `/announcements?species=CAT&color=grey`, so they survive a refresh and can be shared. `fromQueryParams` and `toQueryParams` in `models/announcement-filters.model.ts` read and write them.
- **Location:** the page asks the browser for the user's location (`LocationService`). If it is refused, the radius and "Closest first" are disabled, with a short message. The location is only sent to the backend when a radius or "Closest first" is chosen, because the backend then also filters by radius (10 km by default) and leaves out announcements without coordinates. "Closest first" without a radius asks for 100 km, the maximum. The distance on a card ("1.2 km away") is only known in those cases.
- **Backend:** `AnnouncementService.getAll(filters, location)` sends `type`, `species`, `status`, `color`, `breed`, `area`, `lat`, `lng`, `radiusKm` and `sort` (`newest`, `oldest` or `closest`) as query parameters. The backend sorts, the page shows the announcements in the order it returns them.

## Messages

- `MessageService` (`services/message.service.ts`) calls the messages endpoints.
- **Header:** when logged in, "Messages" shows the number of unread messages, from `GET /messages/unread-count`, asked when the header loads, every 30 seconds (ADR 015), and right after a conversation is loaded (`conversationOpened$`), because the backend then marks its messages as read.
- **`/messages`:** the list of conversations from `GET /conversations`, each linking to `/messages/:announcementId/:withUserId`. A pet without a name shows its species, like on the details page.
- **Conversation page:** loads the announcement and `GET /announcements/{id}/messages?with=<user>`, and reloads the messages every 30 seconds. It opens at the newest message and scrolls to a new one, but does not move while the user reads older messages. Sending posts the text exactly as written, only without spaces at the start and end (max 1000 characters); when the logged-in user is the owner, it also sends `recipientId`, the other user. Enter sends the message and Shift+Enter adds a new line (`sendOnEnter`).

## Notifications

`NotificationService` (`services/notification.service.ts`) calls the endpoints of `docs/api.md` 3.6. `getArea()` returns `null` when the backend answers `404`, which means that no area is set.

- **Bell (`<app-notification-bell>`, in the header next to "Messages", logged in only):** the number of unread notifications, from `GET /notifications/unread-count`, asked when the header loads and every 30 seconds (ADR 015). Over 99 it shows "99+".
- **List:** clicking the bell opens it, in the order of the backend (newest first): type and species ("Lost cat"), the pet name when there is one, the area and the date; unread ones are bold. It closes on a click outside, on Escape and when a page is opened.
- **Reading:** clicking a notification marks it as read and opens the announcement; "Mark all as read" marks all of them. The number changes right away and is then asked again.
- **Empty list:** it says so, and links to the settings when no area is set yet. Otherwise the list ends with "Notification settings".
- **`/notifications/settings`:** a click on the map chooses the center, and the radius is 1, 2, 5, 10 or 20 km, drawn as a circle. A saved area is shown when the page opens and can be removed. A radius set through the API that is not in the list is shown as text, and the next one up is selected.
- **Same page, other announcement:** the details route has `data: { reloadOnParamChange: true }`, so a notification clicked on one announcement loads the other one (`shared/route-reuse.ts`).

## Header

- **Account menu:** when logged in, the user name with `▾` opens a menu with "Profile" and "Log out". It closes on a click outside it, on Escape and when a page is opened. "About" is only in the footer.
- **Over 960px:** the brand, the links (with the notification bell) and the user name on one row; a long user name is cut short.
- **600 to 960px:** two rows: the brand and the user name on top, the links below.
- **Under 600px:** the same two rows, and "Post" instead of "Post announcement", so the links fit on one line.
- **Under 420px:** the links are a little smaller.

## Accounts

`AuthService` (`services/auth.service.ts`) knows who is logged in. Inject it where you need the user:

```ts
private readonly authService = inject(AuthService);
```

| What             | How                                                                                                                                                                                                                                   |
| ---------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Who is logged in | `authService.user()` (`{ id, email, displayName }` or `null`) and `authService.isLoggedIn()` are signals, so templates and `computed` update by themselves.                                                                           |
| Log in           | `authService.login({ email, password })` returns an `Observable<User>`. A wrong email or password is an error with status `401`.                                                                                                      |
| Register         | `authService.register({ email, password, displayName })` creates the account and logs in with it, because the backend does not log in after registering. Errors: `400` with `error.error.fieldErrors`, `409` when the email is taken. |
| Log out          | `authService.logout()` forgets the session. It does not navigate: the caller decides where to go.                                                                                                                                     |
| The token        | `authService.token()`. You do not need it: the interceptor adds `Authorization: Bearer <token>` to every request to the backend, and only to the backend.                                                                             |

- **After a refresh:** the session is kept in `localStorage` (`safepaws.session`), so the user stays logged in. A stored session that has expired is dropped when the app starts.
- **When the token expires:** after 24 hours, or when the backend answers `401` to a request that had the token, the user is logged out and sent to `/login?returnUrl=<the page they were on>`. A `401` on the login itself (wrong password) does not log anyone out, because no token was sent. A `403` (not your announcement) does not either.
- **Pages:** a route that needs an account uses `canActivate: [loggedInGuard]` (see Pages above); inside a page, check `authService.isLoggedIn()` or `authService.user()` for what to show. The `/login` and `/register` pages are not part of the service.
- **Names filled in:** the card forms (boost, tag checkout, support) start with the display name as the holder name, and the tag checkout also as the full name; the user can change them.
- **In tests:** `fakeToken(expiresAtMs)` in `testing/auth.testing.ts` makes a token that looks like the ones of the backend.

## Project structure

```
src/
├── app/
│   ├── pages/        pages (list, form for posting and editing, details, boost checkout, map, login, register,
│   │                 profile, messages, conversation, notifications, notification settings, about, support,
│   │                 tag, tag checkout, not found)
│   ├── components/   reusable pieces (header, footer, notification bell, announcement card, map popup,
│   │                 reward and boost badges, share button, tag preview, partner banners, filter bar, map,
│   │                 the search status of the list and the map, the demo cards of the checkouts)
│   ├── services/     calls to the backend (announcements, accounts, profile, messages, sightings,
│   │                 notifications, statistics, tag orders), route guards, the token interceptor,
│   │                 browser location, AnnouncementSearch, LastFilters
│   ├── models/       data types and labels (Announcement, Photo, User, Message, Sighting, notifications,
│   │                 boost, payment, statistics, tag prices and options, filters, kindLabel, MapPin, Coordinates)
│   ├── shared/       the account rules (display name, password, email), the backend error texts
│   │                 (withFullStop, backendErrorMessage, showFieldErrors), the card form, date formats
│   │                 (DATE_FORMAT, toDateTimeInputValue), the route id, reloading a route on a new id,
│   │                 the Leaflet icons, the styles of the login and register pages
│   └── testing/      test helpers: test announcements (testSummary, testAnnouncement) and fakeToken
├── environments/     backend URL
└── styles.css        global styles and the CSS variables
```

## Conventions

- **Colors, shadows and corners:** only the CSS variables from `src/styles.css` (`var(--color-primary)`, `var(--color-text-muted)`, `var(--radius-control)`...), never hex codes. A new color is first added there as a variable, named by its role.
- **Shared styles:** `src/styles.css` already styles the common pieces, so a page does not style them again, it only sets their spacing:
  - page title: `<header class="page-heading">` with the `<h1>` and an optional intro `<p>`;
  - buttons and links that look like buttons: `.button`, `.button-secondary`, `.button-danger`;
  - form fields: `input`, `select` and `textarea` are styled everywhere, the page only sets their width; under a field, `.field-error` and `.field-hint`;
  - messages: `.status-message` (loading, not found), `.empty-state`, `.error-message` (with `role="alert"`) and `.success-message` (with `role="status"`);
  - `.panel` (a white box), `.back-link` ("← Back to ...") and `.photo-label` ("Lost" or "Found" on a photo).
- **Dates:** the `date` pipe with `DATE_FORMAT` from `shared/date-format.ts` ("30 Oct 2026, 18:00"), inside a `<time [attr.datetime]>`.
- **Types and species:** `TYPE_LABELS` and `SPECIES_LABELS` ("Lost", "Cat"), never the raw `LOST` or `CAT`.
- **Wording:** "lost pet" for LOST, "found animal" for FOUND, "animal" when a text is about both. Every message of the app ends with a full stop; the messages of the backend have none, so they go through `withFullStop` (`shared/messages.ts`). What users write is never changed. Headings, buttons and links have no full stop.
- **Checks:** the same rules and the same words as the backend ("Pet name must be at most 50 characters."). The account rules are in `shared/account-rules.ts`, so every form uses the same ones.
- **Tests:** every test name starts with "should", and the test announcements come from `testing/fixtures.ts`.
- **Formatting:** Prettier (`.prettierrc`). Before a pull request: `npm run test:coverage`, `npm run build` (no warnings) and `npm run format:check` (`npm run format` fixes it).
- **Phone screens:** only three breakpoints, `960px` (tablet), `600px` (phone) and `420px` (small phone). Below 600px every page has a one-column layout; check new pages in DevTools with a phone size.

## Map component

The map uses [Leaflet](https://leafletjs.com/) with [OpenStreetMap](https://www.openstreetmap.org/) tiles (free, no API key). Use it in a page like this:

```ts
imports: [MapView];
```

```html
<app-map [pins]="pins" [center]="center" [zoom]="15" (locationSelected)="onMapClick($event)" />
```

| Input / output       | What it does                                                                                                                                                                                                                     |
| -------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `pins`               | List of `{ latitude, longitude, type, label?, id? }`. `type` is `LOST` (red), `FOUND` (green), `SIGHTING` (primary color), `DRAFT` (grey, a place not saved yet) or `AREA` (primary color, the center of the notification area). |
| `center`             | `{ latitude, longitude }`. Without it, the map shows all of Romania.                                                                                                                                                             |
| `zoom`               | Zoom level used together with `center` (default 15).                                                                                                                                                                             |
| `fitToPins`          | Without a `center`, zooms so that all the pins fit on the screen.                                                                                                                                                                |
| `trail`              | A list of `{ latitude, longitude }` joined by a dashed line, in order (nothing for fewer than 2).                                                                                                                                |
| `circle`             | `{ latitude, longitude, radiusKm }`, a circle drawn around a point.                                                                                                                                                              |
| `popup`              | A `<ng-template let-pin>` shown in a popup when a pin is clicked. `pin.id` finds what it stands for.                                                                                                                             |
| `(locationSelected)` | Emits `{ latitude, longitude }` (6 decimals) where the user clicked.                                                                                                                                                             |

The map does not add a pin by itself when it is clicked. The page decides: for the form, put the clicked location in `pins` and in the latitude and longitude fields. The pin colors are the `--color-lost` and `--color-found` variables in `src/styles.css`. The map is 450px high by default (380px under 960px and 320px under 420px), set another `height` on `app-map` to change it.