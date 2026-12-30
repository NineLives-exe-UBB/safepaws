# Vanessza's decisions and messages

Decisions and team messages for the cards "Announcement details page", "CSS variables", "UI polish and poster redesign", and for the fixes to the existing frontend and backend code before DEMO 1. The sections at the end have the contracts for DEMO 2 (user accounts, then messages, sightings and notifications), the cleanup before DEMO 2, the code cleanup before the final evaluation and the browser pass after it.

## Decisions

### Announcement details page (`/announcements/:id`)

- **Route:** a lazy route placed after `announcements/new`, so `/announcements/new` still opens the form. The browser tab shows the pet name, or the species when there is no name, for example "Misi | SafePaws".
- **States:** loading, not found and error. An id that is not a positive whole number (`abc`, `0`, `-3`) shows "Announcement not found" without calling the backend. A 404 from the backend shows the same page, and any other error shows "Could not load the announcement".
- **Gallery:** the main photo is shown first, like on the card. The photo is shown whole inside a 4:3 frame (`object-fit: contain`), so portrait and landscape photos are neither cropped nor stretched. Thumbnails only appear when there are 2 or more photos. They are buttons, so they also work with the keyboard.
- **Details:** only the fields that are filled in are shown, so there is no empty "Breed". The date label is "Lost on" or "Found on".
- **Contact:** the phone number is a `tel:` link, so it can be called directly from a phone.
- **Status:** "Mark as resolved" and "Mark as active" use `PATCH /announcements/{id}/status`. The button is disabled while saving, so a double click sends one request. The page shows the announcement returned by the backend, so the "Resolved" badge only appears if the change was saved. On an error the status stays as it was.
- **Map:** `<app-map>` with one pin, zoom 15, and no popup. It is hidden when the announcement has no coordinates.
- **Clickable cards:** the species on the card is a link to the details page, stretched over the whole card with `::after`. The "Download poster" button stays on top and works on its own, and the keyboard focus outlines the whole card.
- **After posting:** the form opens the new announcement's details page after 1.5 s (`REDIRECT_DELAY_MS`), so the success message can be read first. "View announcement" in the message goes to the same page.

### CSS variables (`frontend/src/styles.css`)

- **Every color, shadow and corner radius is a variable**, named by its role, not by how it looks:
  - brand: `--color-primary`, `--color-primary-dark`, `--color-primary-light`, `--color-on-primary`
  - announcement types: `--color-lost`, `--color-found`
  - text: `--color-text`, `--color-text-muted`, `--color-text-subtle`
  - surfaces: `--color-background`, `--color-surface`, `--color-surface-muted`, `--color-border`
  - messages: `--color-error`, `--color-error-light`, `--color-error-light-hover`, `--color-success`, `--color-success-light`
  - shadows: `--shadow-card`, `--shadow-card-hover`, `--shadow-pin`, `--shadow-focus`
  - corners: `--radius-control` (6px, buttons and fields), `--radius-card` (8px, cards and boxes)
- **`--color-error` is separate from `--color-lost`:** they have the same red today, but an error message is not a LOST announcement, so changing one must not change the other.
- **Near-identical greys and shadows were merged:** four border greys became `--color-border`, and the card shadows became `--shadow-card`.
- **Kept as plain values on purpose:** the white parts of the map pin (they are part of the icon), the focus ring of the form fields and the active header link (each used once). *(Since 8 Dec these are variables too: `--color-on-primary-hover`, `--shadow-pin` and `--shadow-focus`, so no color is written in a component.)*
- **Style budget:** the `anyComponentStyle` warning is 6 kB instead of 4 kB, because `var(--color-primary)` is longer than `#2f5d62`. The error limit is still 8 kB.

### UI polish

- **One date format:** `DATE_FORMAT` in `frontend/src/app/shared/date-format.ts` ("30 Oct 2026, 18:00"). The card, the popup and the details page use it. The poster uses the same format.
- **Readable type labels:** the LOST / FOUND labels come from `TYPE_LABELS` ("Lost", "Found") and are uppercased with CSS. The text in the page is "Lost", so tests check "Lost", not "LOST".
- **Wording:** "lost pet" for LOST, "found animal" for FOUND, and "animal" when a text is about both. The area field is called "Area" everywhere, including its error messages. Every message ends with a full stop.
- **Buttons:** all buttons and fields have the same corners (`--radius-control`) and bold text (600). Labels such as LOST, FOUND and Resolved keep 4px corners, so they look different from buttons.
- **Resolved cards:** a grey "Resolved" badge in the top right corner, a grey photo and a muted background, like the details page.
- **Phone screens (below 600px):** the header links become 3 equal tabs on one row, the page margins are smaller, and the filter bar has 2 columns. The filter fields have `min-width: 0`, so a long option cannot push the page wider than the screen.  *(Since 8 Dec the header has two rows on a phone instead; see the cleanup section at the end.)*

### Poster redesign (`PosterService`, on top of Alexandru's card)

- **Same behavior as before:** the same endpoint, the main photo (or the first one), the QR code from `QrCodeService`, long texts cut with "...", a fallback font and always one page.
- **Drawn directly on the page:** the poster is drawn with `PdfContentByte` instead of tables, so it can have rounded corners and exact positions.
- **Layout:** large LOST / FOUND / RESOLVED badges in the app colors, a question as the title ("Have you seen Luna?", "Is this your cat?", "Luna is back home!"), the location line, a large rounded photo, the details in two columns, and the contact card with the QR code at the bottom.
- **Equal spacing:** the badge, the title and the location line are the same visible distance apart (`TITLE_GAP`), measured from the letters, not from the line height.
- **The photo fills the free space:** the height of every other part is measured first, and the photo gets what is left (up to 300 pt), so the page is always full.
- **Fonts:** `DejaVuSans.ttf` (regular) was added next to `DejaVuSans-Bold.ttf`, both in `backend/src/main/resources/fonts/`. Both have the Romanian letters.
- **Resolved:** a resolved announcement gets a grey photo, like its card in the app.
- **Long phone numbers** get a smaller font, so they always stay on one line.

### Opening the app from a phone

- **The frontend finds the backend by itself:** `apiUrl` is `` `http://${window.location.hostname}:8080` `` in both environments, so a phone that opens `http://<laptop IP>:4200` calls `http://<laptop IP>:8080`.
- **Two new variables in `.env`:** `FRONTEND_URL` (the address in the poster QR code) and `CORS_ALLOWED_ORIGINS` (the addresses allowed to call the API, comma-separated). Both default to `http://localhost:4200`. The laptop IP only goes in `.env`, never in `.env.example`.
- **Location on a phone:** browsers only give the location on HTTPS or `localhost`, so "Closest first" and the radius filter don't work from a phone over `http://<IP>`. Show them on the laptop.

### Fixes to the existing frontend code

- **Filters in the URL:** names that every JavaScript object has (`constructor`, `toString`...) are ignored, using `Object.hasOwn`.
- **Form:**
  - every field is locked while the announcement is being sent, and map clicks are ignored;
  - the map pin follows the chosen type (red or green) and the values stay when the type changes;
  - names, breeds and colors accept real values such as "Mix (50/50)" or "Ana-Maria O'Brien";
  - the contact name cannot be only spaces, and the date cannot be in the future;
  - validation errors from the backend (`fieldErrors`) are shown under the matching field.

## Messages

### Everyone

> Everything for DEMO 1 is on main. After pulling, run `npm install` in `frontend`. The `.env` has two optional new variables, `FRONTEND_URL` and `CORS_ALLOWED_ORIGINS`. You only need them to open the app from a phone: put `http://<your laptop IP>:4200` in `FRONTEND_URL` and add it to `CORS_ALLOWED_ORIGINS`, restart the backend, and start the frontend with `npm start -- --host 0.0.0.0`. The phone has to be on the same Wi-Fi.
>
> The next migration is still `V6`.

### Luca and Victor

> From now on, please use only the CSS variables from `src/styles.css` instead of hex codes or pixel values for colors, shadows and corners (`var(--color-primary)`, `var(--color-text-muted)`, `var(--radius-control)`...). If you need a new color, add a variable there first.
>
> Dates: use `DATE_FORMAT` from `shared/date-format.ts` with the `date` pipe. Types and species: use `TYPE_LABELS` and `SPECIES_LABELS`, never the raw `LOST` or `CAT`.
>
> Wording: "lost pet" for LOST, "found animal" for FOUND, "animal" for both, "Area" for the area field, and a full stop at the end of every message.

### Luca

> The details page is on main at `/announcements/:id`, so "View details" in the map popup works now and there is nothing to change. The page uses `<app-map>` with one pin, `[zoom]="15"` and no popup.

### Jessica

> New numbers for `testing.md`: 214 frontend tests, about 95% line coverage. 127 backend tests, 97% instruction coverage.
>
> New manual scenarios:
> - **Details page:** click a card (the photo, the date, anywhere except "Download poster"), and the details page opens. Announcements 9, 13 and 21 have 2 photos: clicking a thumbnail changes the big photo. The phone number is a link. "← Back to announcements" goes back to the list.
> - **Status:** "Mark as resolved" shows the "Resolved" badge and a grey photo, and it stays after a reload. "Mark as active" removes it. With the backend stopped, the button shows "Could not update the status. Please try again." and the status does not change.
> - **Not found:** `/announcements/9999` and `/announcements/abc` show "Announcement not found".
> - **After posting:** the success message shows, and after about 1.5 s the new announcement's details page opens.
> - **Resolved in the list:** choose Status "Resolved", and the cards have the "Resolved" badge and a grey photo.
> - **Keyboard (Chrome):** Tab through the list, and the whole card is outlined; Enter opens the details page.
> - **Phone (DevTools, iPhone SE):** no horizontal scrolling on any page, the filters are in 2 columns, the header links fit on one row.
> - **Poster:** check a LOST one, a FOUND one without a name, and a resolved one. Everything fits on one page, and the QR code opens the details page.
>
> H11 is not blocked anymore.

### Alexandru

> I redesigned the poster on top of your card #33, so it looks like the app. The behavior is the same: the main photo, the QR code, long texts cut with "..." and one page. The texts changed ("Have you seen Oscar?", "If you see Oscar, please call", "Recognize this cat? Please call"), so `PosterServiceTest` was updated and has 2 new tests. There is a new font file, `DejaVuSans.ttf`, next to the bold one.

### Patrick

> The details page uses your `PATCH /announcements/{id}/status` for "Mark as resolved" and "Mark as active", and shows the announcement your endpoint returns.

## Documentation updated

- `architecture.md`: the colors are CSS variables in `frontend/src/styles.css`, named by role, and components use them with `var(--name)`, never hex codes. The frontend tree should list `pages/announcement-details` and `shared/date-format.ts`.
- `usage-guide.md`:
  - **Viewing an announcement:** click any card in the list, or "View details" on a map pin, to open the full announcement: photos, details, the contact (tap the phone number to call), the location on the map and the printable poster.
  - **Marking it as resolved:** when the pet is back home, press "Mark as resolved". The announcement gets a "Resolved" badge and leaves the default list. "Mark as active" reverts it.
- `decisions.md`: ADR 010 to ADR 013 (no accounts in DEMO 1, poster, CSS variables, configuration and phone access).
- `testing.md`: the numbers and scenarios in the message for Jessica.
- `frontend/README.md`: Node 22.22.3+ or 24.15.0+, and remove the mentions of the map and of `shared/`.
- `backend/README.md`: `FRONTEND_URL` and `CORS_ALLOWED_ORIGINS`.

---

## DEMO 2: user accounts

Decisions and team messages for the cards until 18.11. The reasons are in ADR 014 (`decisions.md`).

### Endpoints

All requests and responses use JSON. Errors use the usual `ErrorResponse` format (see `api.md`), and messages have no full stop at the end, like the rest of the API.

**`POST /auth/register`** (public) – Antonia

```json
{ "email": "ana@safepaws.dev", "password": "SafePaws1!", "displayName": "Ana Pop" }
```

- `201 Created` → the new user (never the password):
  ```json
  { "id": 1, "email": "ana@safepaws.dev", "displayName": "Ana Pop" }
  ```
- `400` with `fieldErrors`:
  - `email`: "Email is required", "Email must be a valid email address", "Email must be at most 255 characters"
  - `password`: "Password is required", "Password must have at least 8 characters, one uppercase letter, one digit and one special character", "Password must be at most 72 characters"
  - `displayName`: "Display name is required", "Display name must be at most 50 characters" *(Since the code cleanup: 2 to 50 characters, "Display name must be between 2 and 50 characters", the same rule as on the profile.)*
- `409 Conflict` → "Email is already registered"
- The email is trimmed and saved in lowercase. A special character is anything that is not a letter or a digit.
- Registering does not log the user in: the frontend calls `/auth/login` right after.

**`POST /auth/login`** (public) – Alexandru

```json
{ "email": "ana@safepaws.dev", "password": "SafePaws1!" }
```

- `200 OK`:
  ```json
  {
    "token": "<JWT>",
    "expiresAt": "2026-11-16T14:30:00",
    "user": { "id": 1, "email": "ana@safepaws.dev", "displayName": "Ana Pop" }
  }
  ```
- `401 Unauthorized` → "Invalid email or password" (the same message for an unknown email and for a wrong password, so nobody can find out which emails have an account)
- The email is trimmed and capital letters do not matter, like when registering. A missing or blank field, a missing body and a password over 72 bytes give the same `401`, so login never answers `400`.

**`GET /auth/me`** (logged in) – Alexandru

- `200 OK` → the user, same shape as `user` above
- `401 Unauthorized` → "Authentication is required"

**`PUT /announcements/{id}`** (owner only) – Antonia

- The body is the same as for `POST /announcements`, with the same validations. Every field is replaced.
- The status and the photos do not change here: the status has its own endpoint, and photos are added with `POST /announcements/{id}/photos`.
- `200 OK` → the announcement, same shape as `GET /announcements/{id}`

### Who can do what

| Endpoint | Without an account | Another user | Owner |
|---|---|---|---|
| `GET /announcements`, `GET /announcements/{id}`, photos, posters | ✅ | ✅ | ✅ |
| `POST /announcements` | 401 | ✅ (becomes the owner) | – |
| `PUT /announcements/{id}` | 401 | 403 | ✅ |
| `PATCH /announcements/{id}/status` | 401 | 403 | ✅ |
| `POST /announcements/{id}/photos` | 401 | 403 | ✅ |

- **401** → "Authentication is required" (no token, or the token is invalid or expired)
- **403** → "You can only change your own announcements"
- The checks run in this order: 401, then 400 (validation), then 404, then 403.
- On public endpoints an invalid or expired token is ignored: the request works as if there were no token, so the list never breaks.
- `GET /announcements`, `GET /announcements/{id}` and the responses of `POST`, `PUT` and `PATCH` include `"ownerId": 1` only on the single announcement; the list (`GET /announcements`) does not need it.
- *(Since DEMO 3 `POST /announcements/{id}/boost` follows the same rules as the status. The full table, with every endpoint added later, is in `api.md`, section 1.)*

### Token

- Header: `Authorization: Bearer <token>`
- HS256, signed with `JWT_SECRET` from `.env`, valid for 24 hours. The token holds the user id.
- `CORS_ALLOWED_ORIGINS` must allow the `Authorization` header.

### Demo accounts (V6, Matei)

| Email | Display name | Password |
|---|---|---|
| `ana@safepaws.dev` | Ana Pop | `SafePaws1!` |
| `mihai@safepaws.dev` | Mihai Rus | `SafePaws1!` |
| `elena@safepaws.dev` | Elena Moldovan | `SafePaws1!` |

The existing announcements are shared between these three accounts.

### Messages

**Everyone**

> The cards until 18.11 are on Trello, and the contract is above. Please use exactly these endpoints, field names and messages, so the frontend and the backend fit together on the first try. Every PR needs one approval from someone other than its author.
>
> Order: Matei (V6, V7) → Antonia (PR 1) → Alexandru → Patrick → Antonia (PR 2) and Matei (V8). Luca and Victor can start right away from the contract. When your PR is merged, write it in the chat, because someone is waiting for it.
>
> Only Matei writes migrations: V6 and V7 now, V8 after Patrick.

**Antonia and Alexandru**

> The password hashing (`PasswordEncoder`, BCrypt) is defined once, by Alexandru in the security config. Antonia uses it for register, Alexandru for login. Antonia, please push the `User` entity and repository in a separate commit first, so Alexandru can start the login.

**Patrick and Antonia**

> Patrick writes the owner check once (for the status and the photos). Antonia reuses it for editing in her second PR.

**Luca and Victor**

> Luca, please open a small PR with only the `AuthService` first (it can return test data until the backend is ready), because Victor’s pages use it. Victor, “Mark as resolved” compares `ownerId` with the logged-in user’s `id`; until Patrick’s PR is merged, you can test it with a hand-written `ownerId`.

**Tudor**

> `JWT_SECRET` has to be in `.env.example` together with Alexandru’s PR, otherwise nobody’s backend starts after pulling. The request file is needed by Jessica for testing the editing.

---

## Messages, sightings and notifications (until 02.12)

The contract for the cards until 02.12. How the frontend gets new messages and notifications is in ADR 015 (`decisions.md`). All rules from the user accounts contract still apply: the `Authorization: Bearer <token>` header, the `ErrorResponse` format, messages without a full stop, and the checks in this order: 401, 400, 404, 403.

### Messages – Antonia

A conversation is every message about one announcement between the same two people: the owner and someone who wrote to them.

**`POST /announcements/{id}/messages`** (logged in)

```json
{ "body": "Hi! I think I saw your cat near the park.", "recipientId": null }
```

- Someone who is not the owner leaves out `recipientId`: the message always goes to the owner.
- The owner must give `recipientId`: the person they answer, who must have written about this announcement before.
- `201 Created` → the message:
  ```json
  { "id": 12, "senderId": 2, "recipientId": 1, "body": "Hi! I think I saw your cat near the park.", "createdAt": "2026-11-25T18:40:00", "readAt": null }
  ```
- `400` with `fieldErrors`:
  - `body`: "Message is required", "Message must be at most 1000 characters"
  - `recipientId`: "Recipient is required" (the owner did not give one), "Recipient has not written about this announcement" (also when the owner names themselves), "Invalid value '2.5'" (not a whole number)
- `403` → "You can only write in your own conversations" (someone who is not the owner gives a `recipientId` other than the owner)
- `404` → "Announcement not found with id: {id}"

**`GET /announcements/{id}/messages?with={userId}`** (logged in)

- The messages between me and `userId` about this announcement, oldest first. Someone who is not the owner can leave out `with`: it means the owner.
- Opening the conversation marks the messages I received in it as read.
- `200 OK` → a list of messages, same shape as above
- `400` → `with`: "Conversation partner is required" (the owner left out `with`)
- `403` → "You can only read your own conversations" (when the owner is not part of the pair)
- `404` → "Announcement not found with id: {id}"

**`GET /conversations`** (logged in)

- All my conversations, the one with the newest message first:
  ```json
  [
    {
      "announcementId": 1,
      "petName": "Mitzi",
      "species": "CAT",
      "type": "LOST",
      "otherUser": { "id": 2, "displayName": "Mihai Rus" },
      "lastMessage": { "body": "Hi! I think I saw your cat...", "createdAt": "2026-11-25T18:40:00", "fromMe": false },
      "unreadCount": 1
    }
  ]
  ```

**`GET /messages/unread-count`** (logged in)

- `200 OK` → `{ "count": 3 }` (for the header; called every 30 seconds)

### Sightings – Patrick

**`GET /announcements/{id}/sightings`** (public)

- `200 OK` → the trail, in the order the pet was seen (`seenAt`):
  ```json
  [
    {
      "id": 4,
      "latitude": 46.7571,
      "longitude": 23.5547,
      "seenAt": "2026-11-24T19:30:00",
      "note": "Under a parked car, very scared",
      "reporter": { "id": 2, "displayName": "Mihai Rus" },
      "createdAt": "2026-11-24T19:45:00"
    }
  ]
  ```
- `404` → "Announcement not found with id: {id}"

**`POST /announcements/{id}/sightings`** (logged in)

```json
{ "latitude": 46.7571, "longitude": 23.5547, "seenAt": "2026-11-24T19:30:00", "note": "Under a parked car, very scared" }
```

- `201 Created` → the sighting, same shape as above
- `400` with `fieldErrors`:
  - `latitude`, `longitude`: "Latitude is required", "Latitude must be between -90 and 90", and the same for longitude
  - `seenAt`: "Seen at is required", "Seen at cannot be in the future", "Seen at cannot be before the pet was lost"
  - `note`: "Note must be at most 500 characters" (optional)
- Anyone logged in may add one, the owner too. The note is trimmed, and an empty note is saved as `null`.
- `400` → "Sightings can only be added to active lost pet announcements" (a FOUND or a resolved announcement)
- `404` → "Announcement not found with id: {id}"

**`DELETE /sightings/{id}`** (logged in)

- `204 No Content`
- `403` → "You can only delete your own sightings or sightings on your announcements"
- `404` → "Sighting not found with id: {id}"

### Notifications – Alexandru

A user chooses an area (a point and a radius). When a new announcement is posted inside it, they get a notification. The author never gets one for their own announcement, and an announcement without coordinates sends none.

**`GET /notifications/area`** (logged in)

- `200 OK` → `{ "latitude": 46.7571, "longitude": 23.5547, "radiusKm": 3 }`
- `404` → "Notification area is not set"

**`PUT /notifications/area`** (logged in)

- The body is the same as the answer above. `200 OK` → the saved area.
- `400` with `fieldErrors`: "Latitude is required", "Latitude must be between -90 and 90" (the same for longitude), `radiusKm`: "Radius is required", "Radius must be between 1 and 20 km", "Radius must be a whole number of km" (for example `2.5`, which is never cut to `2`)

**`DELETE /notifications/area`** (logged in)

- `204 No Content` (no more notifications; the old ones stay)

**`GET /notifications`** (logged in)

- My last 50 notifications, newest first:
  ```json
  [
    {
      "id": 7,
      "announcement": { "id": 31, "type": "LOST", "species": "DOG", "petName": "Bruno", "area": "Grigorescu, Cluj-Napoca" },
      "createdAt": "2026-11-26T10:05:00",
      "read": false
    }
  ]
  ```

**`GET /notifications/unread-count`** (logged in)

- `200 OK` → `{ "count": 2 }`

**`PATCH /notifications/{id}/read`** and **`PATCH /notifications/read-all`** (logged in)

- `204 No Content`
- `404` → "Notification not found with id: {id}" (also for someone else's notification, so nobody can find out which ids exist)

### Optional phone – Matei (V9), Antonia, Alexandru, Victor

- `contactPhone` is optional in `POST` and `PUT /announcements`. When it is filled in, the same validation as now applies.
- An announcement without a phone has `"contactPhone": null` in every answer.
- The poster then shows “Scan the QR code to send a message” instead of the phone number.

### Messages

**Everyone**

> The contract for the cards until 02.12 is above. Please use exactly these endpoints, field names and messages. The tables for messages and sightings already exist from V7, so Antonia and Patrick can start right away; Alexandru starts after Matei's V9. Luca and Victor can start from the contract with test data.

**Matei**

> V9: the `notifications` table, the notification area on `users` (a point and a radius in km) and the optional `contact_phone`. You choose the column names; the API above stays the same. *(Matei named the table `notification`, singular like the others; see `matei-decisions.md`.)*

---

## Cleanup before DEMO 2

### Backend

- **Sightings use the contract's messages:** `Sightings can only be added to active lost pet announcements` (as the message, not a field error), `Seen at ...` for the time, `You can only delete your own sightings or sightings on your announcements` and `Sighting not found with id: {id}`.
- **No number is cut:** a number with decimals for a whole-number field is a `400` (`spring.jackson.deserialization.accept-float-as-int=false`), so `"recipientId": 2.5` is no longer read as `2`. The notification radius is read as a decimal and checked with `@WholeNumber`, so `2.5` gives `Radius must be a whole number of km`.
- **`JWT_SECRET` needs at least 32 characters** (256 bits for HS256). A shorter or blank one stops the backend at startup with `JWT_SECRET must be at least 32 characters`.
- **Every time in the API has whole seconds** (`ApiTime`), including the error `timestamp`.
- **Optional texts:** an empty or blank `petName`, `breed`, `color`, `distinctiveMarks` or `contactPhone` is saved as `null`; `area` and `contactName` lose their spaces at the ends.
- **`CurrentUserService`** replaces `AnnouncementOwnershipService`: it gives the logged-in user and checks the owner.
- **Formatting:** all Java files are formatted with IntelliJ (max one blank line). The migrations were not reformatted, because that would change their Flyway checksums.

### Frontend

- **What users write is never changed:** the conversation page no longer adds a full stop, so `Thank you!` stays `Thank you!` and 1000 characters are accepted. The full stop rule is for the app's own messages; the backend's messages get one through `withFullStop` (`shared/messages.ts`), also on the announcement form.
- **Conversation page:** opens at the newest message, follows a new one, and does not move while the user reads older ones. Dates use `DATE_FORMAT`, and a pet without a name shows its species.
- **"Send a message"** always links to the conversation; a guest goes through `loggedInGuard` to the login and comes back to the conversation.
- **Unread count:** the header asks again right after a conversation is opened (`MessageService.conversationOpened$`), because the backend marks it as read then.
- **Header:** two rows below 960px; below 600px without the display name and with "Post" instead of "Post announcement". *(Since 30 Dec the display name opens the account menu and is shown on a phone too; see the browser pass at the end.)*
- **Coverage includes every file of `src/app`**, so a page without tests shows up with 0%. `npm run format` and `npm run format:check` run Prettier on `src`.
- **One copy of every helper:** `safeReturnUrl` (`auth.service.ts`), `toDateTimeInputValue` (`shared/date-format.ts`), `withFullStop` (`shared/messages.ts`).

### Messages

**Everyone**

> The cleanup before DEMO 2 is on main. Three things after pulling:
>
> 1. `JWT_SECRET` in your `.env` needs at least 32 characters, otherwise the backend does not start (`JWT_SECRET must be at least 32 characters`). Make a new one with `openssl rand -base64 48`.
> 2. Every Java file was reformatted and every frontend file went through Prettier. If you have an open branch, merge `main` into it (`git merge origin/main`) before you continue, and expect conflicts that are only spaces.
> 3. In the frontend, run `npm ci`, and before a PR `npm run format:check` (or `npm run format` to fix it).

**Luca**

> The sighting errors of the backend changed to the contract's texts (`Seen at cannot be in the future`, `Sightings can only be added to active lost pet announcements`...). The details page already shows whatever the backend sends, with a full stop, so nothing to change; the tests use the new texts.

---

## Code cleanup before the final evaluation

Branch `chore/code-cleanup`, one pull request with 26 commits, before the final evaluation of 16–17 Jan 2027. Nothing new for the user, apart from the fixes below; the aim is code that is uniform and easy to read in every part of the project. The reasons for the error format and the shared rules are in ADR 016 (`decisions.md`).

### Backend

- **One way to report an error:** every service throws one of the `ApiException` subclasses (`NotFoundException`, `ForbiddenException`, `BadRequestException`, `InvalidRequestException` with field errors, `UnauthorizedException`, `PaymentException`...), each with its status, never `ResponseStatusException`. `GlobalExceptionHandler` turns all of them into the same `ErrorResponse`.
- **One way to get the logged-in user:** `CurrentUserService` everywhere, including `GET /auth/me`; nothing reads `SecurityContextHolder` directly.
- **Rules written once:** `validation/` has `PasswordRules`, `DisplayNameRules`, `EmailRules` and `CoordinateRules`, with their limits and messages. Register and the profile now accept exactly the same display names (2 to 50 characters) and passwords, and every email field (register, boost, tag order) the same emails.
- **Responses built in one place:** each response DTO has its own `from(...)` method (for example `PhotoResponse.from`, `NotificationAreaResponse.from`).
- **One path style:** the `/api` prefix is gone, so the profile, the statistics, the boost and the tag orders are `/users/me/...`, `/stats`, `/announcements/{id}/boost` and `/tag-orders`, like every other endpoint. `GET /users/me` is removed: the profile reads the user from the login and from `GET /auth/me`.
- **The boost body has the card under `card`**, like a tag order: `{ "card": { ... }, "email": "..." }`.
- **Fixes:** a boost counts only while the announcement is `ACTIVE` (`Announcement.isBoostedAt`), so a resolved announcement is no longer shown first; an announcement has at most 5 photos, counting the ones it already has; a request can carry 30 MB of photos.
- **Tests:** shared helpers in `src/test/java/.../support/` (`TestEntities`, `SecurityTestSupport`) instead of building users and the security context in every test. JaCoCo still needs 70% instruction coverage.
- **Javadoc** on the public classes and on every method whose name does not say everything.

### Frontend

- **Shared styles:** the page title (`.page-heading`), the buttons, the form fields with `.field-error` and `.field-hint`, the messages (`.status-message`, `.empty-state`, `.error-message`, `.success-message`), `.panel`, `.back-link`, `.photo-label` and `.password-rules` are styled once in `styles.css`; a page only sets their spacing. The login and register pages share `shared/auth-page.css`, and their own CSS files are gone.
- **A global name is never reused:** the bell's list was `.panel` and became `.dropdown`, and the photo label is `.photo-label`, apart from the type label on the profile.
- **Three breakpoints only:** `960px`, `600px` and `420px`. Below 420px the header hides the "About" link, which stays in the footer. *(Since 30 Dec "About" is only in the footer.)*
- **Rules like the backend:** `shared/account-rules.ts` (`displayNameValidator`, `PASSWORD_PATTERN`, `emailValidator`), with the same limits and messages as `validation/`. The backend's field errors are shown under their fields with `showFieldErrors` (`shared/messages.ts`).
- **New shared pieces:** `<app-search-status>` (the loading, error and empty messages of the list and the map), `<app-demo-cards>` (the test cards box on both checkout pages), `shared/route-id.ts` (reading a positive id from the route) and `models/payment.model.ts`.
- **Naming:** the `AuthService` field is called `authService` in every component; dates are inside `<time datetime>`; every test name starts with "should".
- **Test helpers in one folder:** `src/app/testing/` has `auth.testing.ts` (moved from `services/`) and `fixtures.ts` (`testSummary`, `testAnnouncement`). The coverage report leaves out `src/app/testing/**`.

### Messages

**Everyone**

> The code cleanup is on `main` (PR `chore/code-cleanup`). After pulling:
>
> 1. In the frontend run `npm ci`, then `npm run test:coverage` once to see that everything passes on your machine.
> 2. If you have an open branch, merge `main` into it before you continue. Expect conflicts in `styles.css` and in the component CSS files, where the shared classes replaced the local ones.
> 3. If your branch calls `/api/...` or `GET /users/me`, change it to the paths without `/api`; the profile takes the user from `authService`.
> 4. A new error in the backend is an `ApiException` subclass, a rule used twice goes into `validation/` (and `shared/account-rules.ts` if a page checks it too), and a test uses the helpers in `support/` or `src/app/testing/`. The rules are in `workflow.md`, section 5.

**Luca and Victor**

> Use the shared classes from `styles.css` for titles, buttons, fields, errors and messages, and never give a component class the name of a global one. Only the breakpoints 960, 600 and 420. `auth.testing.ts` is now in `src/app/testing/`, so update the import if your branch has a new spec.

**Jessica**

> New numbers for `testing.md`: 678 frontend tests, 98.7% statements. New manual scenarios: a 6th photo (API and form), a display name of 1 and of 51 characters, `The passwords do not match.` on register, and a resolved announcement that was boosted (not first in the list, no badge). They are in `testing.md` (B11, I16, M5, M14) and `test-plan.md`.

**Tudor**

> Every file in `docs/` and the three README files were checked against the code and updated in the same PR: the paths without `/api`, the boost body, the 5-photo limit, the display name rule, the error format (`api.md`, section 4) and ADR 016 in `decisions.md`.

---

## Browser pass before the final evaluation

Branch `fix/ui-polish`, after the code cleanup: every page opened in the browser on the laptop, logged out and logged in, and fixed where it looked wrong or behaved oddly. Phone sizes were not part of this pass.

### Frontend

- **Account menu in the header:** logged in, the header was crowded, so the display name with `▾` now opens a menu with **Profile** and **Log out**. It closes on a click outside it, on Esc and when a page opens. **Post announcement** is a white button, and **About** is only in the footer.
- **Cards of the same height:** in a row of the list every card has the height of the tallest one, and **Download poster** sits at the bottom. The reward and boost badges are on the photo, next to the LOST / FOUND label, and the pet name is in the title, after the species (`Cat · Pufi`).
- **Buttons on the details page:** links styled as buttons now have `box-sizing: border-box`, so they are as tall as the real buttons. **Send a message** (for everyone except the owner) is full width, with **Download poster** and **Share** as two halves below it. The owner's row has **Boost** (or `Boosted until <date>`), **Edit** and **Mark as resolved**.
- **"Found other" is gone:** `kindLabel` in `models/announcement.model.ts` says "Lost pet" / "Found animal" for the species Other, everywhere a type and a species are shown together (details page, share text, notifications).
- **Filters kept on the way back:** `LastFilters` (`services/last-filters.ts`) keeps the last filters of the list, so `← Back to announcements` opens the list as it was.
- **Map without Sort by:** the order does not matter on a map, so the filter bar hides it there (`showSort`).
- **Dropdown arrows:** every `select` has its own arrow, further from the edge.
- **Edit page:** **Save changes** stays disabled until something changes, and **Cancel** goes back to the announcement. Cancel is a neutral button, not red, because it does not delete anything.
- **Names filled in:** the holder name on the boost, the tag checkout and the support page, and the full name on the tag checkout, start with the display name; the user can change them.
- **Messages:** **Enter** sends, **Shift+Enter** adds a new line, with a hint under the box.
- **Profile:** the read-only email field shows the "not allowed" pointer (`input[readonly]`).
- **Support page:** choosing an amount opens a card form under the buttons, and **Donate N lei** thanks the user. It is frontend only: nothing is sent to the backend and nothing is paid.
- **Bone tag:** the bone keeps its shape, with the QR code on the left and the name and `SafePaws` next to it, in a smaller font for long names.
- **About page:** new texts for "How it works", and the team: *a team of nine Computer Science students at BBU, in Cluj-Napoca, with the wish that no pet stays lost for long.*

### Backend

- **One boost at a time:** while a boost is running, `BoostService` answers `400 This announcement is already boosted`, checked after the `ACTIVE` check and before the card, so nothing is paid. A new boost can be bought once the last one has ended. Before, a second payment restarted the 7 days and the owner paid again for days they already had. The boost page shows the same message, and the details page shows `Boosted until <date>` instead of the button.
- **`V11__demo_contacts_match_owners.sql`:** on "My announcements" Ana saw other people as the contact of her own announcements, because `V2` and `V3` were written before the accounts. `V11` makes every owner the contact of their own demo announcements, with one phone per account (Ana `0700000101`, Mihai `0700000102`, Elena `0700000103`). The migration tests now find the demo announcements by id or pet name, and `DemoContactsMigrationTest` checks the new contacts. Written by me as an exception, with Matei told; the next migration is `V12`, and only Matei writes migrations again.
- **`auth.http`:** the boost requests run the card errors first, then the boost that works, then the second boost (`400`). The examples use Ana's new phone.

### Messages

**Everyone**

> The browser pass is on `main` (PR `fix/ui-polish`). After pulling, run `docker compose down -v` and `docker compose up -d`, because `V11` changes the demo contacts. In IntelliJ, turn off **Actions on Save → Reformat code** for SQL files, or it reformats a migration as soon as you save it and its Flyway checksum changes.

**Matei**

> I added `V11__demo_contacts_match_owners.sql` (the demo contacts become their owners, with one phone per account), so your next migration is `V12`. The details are in the note at the end of `matei-decisions.md`.

**Patrick and Luca**

> A second boost is refused while the first one is running: `400 This announcement is already boosted`, before the card is checked. The boost page shows it, and the details page shows `Boosted until <date>` instead of the button.

**Jessica**

> New numbers: 555 backend tests (97.3% instructions, 86.7% branches) and 704 frontend tests (98.3% statements). New or changed scenarios: H12, J10, L2, L7, L10, M1, M10, M15 and O10 in `testing.md`, and B3, B6, B13, I3 and I4 in `test-plan.md`.

**Tudor**

> The docs and the three README files were updated in the same PR: the account menu, the second boost, `V11` and `V12`, the donation form, the map without sort, the edit page, Enter to send, the filters on the way back and the new test numbers.