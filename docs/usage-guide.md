# Usage & Setup Guide

This guide has two parts: how to use the app (section 0), and how to set it up and test it locally (sections 1 to 3).

## 0. Using SafePaws

Open `http://localhost:4200` (see section 2 to start it). The header has **Announcements** and **Map**, plus **Log in** and **Register** when you are not logged in. Once you are logged in it shows **Messages** (with the number of unread messages), the notifications bell and **Post announcement** instead, and on the right your display name with a small arrow (`Ana Pop ▾`). Clicking your name opens a menu with **Profile** and **Log out**; it closes when you click outside it, press Esc or open another page. The footer has **About** and **Support our platform**. On a narrow screen the header takes two rows: the brand and your name on top, the links below (on a phone **Post** instead of **Post announcement**).

Reading is public: the list, the map, an announcement's page, its sightings, the posters, sharing, and the About, Support and SafePaws Tag pages work without an account. Posting, editing, resolving and boosting an announcement, sending messages, adding sightings, notifications, your profile and ordering a tag need you to be logged in. For a local demo you can use the demo accounts in the root `README.md` (for example `ana@safepaws.dev` / `SafePaws1!`).

### Creating an account (`/register`)
1. Click **Register** in the header (or **Create an account** on the login page).
2. Enter your **email address**, a **display name** (shown in the header) and a **password**. The email needs the usual form, like `name@example.com`; otherwise the form says `Enter a valid email address.` The password needs at least 8 characters, one uppercase letter, one digit and one special character (anything that is not a letter or a digit); the checklist under the field ticks each rule as you type. The maximum is 72 bytes, so about 72 characters without diacritics.
3. Enter the password again in **Confirm password**. If they differ, the form says `The passwords do not match.`
4. Click **Create account**. You are logged in straight away and taken back to the page you came from (or to the announcements list).
- If the email already has an account (capital letters do not matter), the form says `This email address is already registered.`
- Your email is saved in lowercase, without spaces at the ends. The display name must have 2 to 50 characters (spaces at the ends do not count).

### Logging in (`/login`)
1. Click **Log in** in the header.
2. Enter your **email address** and **password**, and click **Log in**.
3. You are taken back to the page you came from (or to the announcements list). Your display name appears in the header.
- A wrong email or password shows `Invalid email or password.` The message is the same for both, so it does not reveal which emails have an account.
- You stay logged in for **24 hours**, also after closing the browser (the session is kept in the browser's local storage). After that you are sent to the login page and brought back to the page you were on once you log in again.
- **Log out**, in the menu under your name in the header, logs you out on this browser.
- While you are logged in, `/login` and `/register` take you to the announcements list.

### Your announcements
- An announcement you post is yours.
- Only you can edit it, mark it resolved or active, add photos to it and boost it. **Edit**, **Boost for 7 days · 9.99 lei** and **Mark as resolved** / **Mark as active** are shown only to the owner; everyone else sees **Send a message** instead.
- All your announcements, active and resolved, are on your profile (see **Your profile** below).

### Browse announcements (`/announcements`)
- Each card shows the main photo (or `No photo`), a LOST or FOUND label, the species, the pet name when there is one, the area and the date.
- By default you see only active announcements, newest event first. Resolved announcements (Status: Resolved) have a grey **Resolved** badge and a grey photo.
- Click anywhere on a card to open the announcement (see **View an announcement** below).
- **Download poster** on a card downloads a printable PDF poster for that announcement.

### Filter and sort
The filter bar above the cards narrows the list:
- **Type**, **Species** and **Status** dropdowns. Status is either Active (the default) or Resolved.
- **Color**, **Breed** and **Area** text fields. They match part of the text and ignore upper/lower case and diacritics, so `manastur` finds `Mănăștur`. The list updates shortly after you stop typing.
- **Radius** (within 1, 5, 10, 25, 50 or 100 km) and **Sort by** (Newest first, Oldest first, Closest first). For a radius or Closest first, the browser asks for your location, and each card then shows how far away it is (`1.2 km away`). If you refuse the location, these two options are disabled.
- The filters are kept in the address, so you can reload the page or share a filtered list. **Clear filters** appears when a filter is active and removes them. If nothing matches, the page says `No announcements match your filters.`

### Map (`/map`)
- A pin for each announcement that has a location: red for lost, green for found.
- If you allow your location, the map starts around you; otherwise it zooms so that all the pins fit.
- Click a pin to see the photo, the name (or species), the area and the date. **View details** opens the announcement.
- The filter bar works like the one on the list, and the same filters give the same announcements, but without **Sort by**: the order does not matter on a map. Announcements without a location are counted in a note above the map.

### Post an announcement (`/announcements/new`)
You need to be logged in: the **Post announcement** link only appears in the header after you log in, and opening `/announcements/new` without an account takes you to the login page, then back to the form.

1. Choose **Lost pet** or **Found animal**, and the **Species** (required).
2. Optionally add the pet name, breed, color and distinctive marks. For a lost pet you can also offer a **Reward (lei)** (see **Adding a reward** below).
3. Enter the **date and time** (not in the future) and the **area**, then click the map to **pinpoint the location** (all required). If you allow your location, the map starts around you.
4. Enter **your name** (required) and, optionally, a **phone number** (7–15 digits, optionally starting with `+`). Without a phone, people can reach you only through messages.
5. Optionally choose up to 5 photos (JPG or PNG, max 5 MB each). The first one becomes the main photo; **Remove** takes a photo out. A photo over the limit is not added, and the form says why.
6. Click **Submit announcement**. The form is locked while it is being sent. After the success message, the new announcement opens. If the announcement was created but the photos failed, fix or remove the photos and submit again: only the photos are sent again.

### View an announcement (`/announcements/{id}`)
- Opened by clicking a card in the list, **View details** on a map pin, or the QR code on a poster.
- **Back to announcements**, at the top, brings back the list with the filters you had chosen.
- Shows the photos (click a thumbnail to see another one), the details that were filled in, the date it was lost or found, the area and when it was posted.
- **Contact:** the name and the phone number, when there is one. On a phone, tap the number to call.
- **Send a message:** shown to everyone except the owner; see **Sending a message** below.
- **Location:** a small map with the pin, when the announcement has one. For a lost pet it also shows the sightings (see **Adding a sighting** below).
- **Badges:** `Reward: 200 lei` when the owner offers a reward, and `Boosted` while a boost is running on an active announcement. The same badges are on the cards in the list (the map popup shows the reward).
- **Download poster:** the printable PDF poster.
- **Share:** only while the announcement is active; see **Sharing an announcement** below.
- **Edit:** only for the owner; see **Editing an announcement** below.
- **Boost for 7 days · 9.99 lei:** only for the owner, while the announcement is active and not boosted already; see **Boosting an announcement** below. While a boost is running, the button is replaced by `Boosted until <date>`.
- **Mark as resolved:** only for the owner, when the pet is back home. The announcement gets a **Resolved** badge and a grey photo, and leaves the default list. **Mark as active** reverts it.
- A link to an announcement that does not exist shows `Announcement not found`, with a link back to the list. Any other address that is not a page of the app shows `This page does not exist`, with links to the announcements, the map and the About page.

### Adding a reward
A lost pet can have a reward, to encourage people to look for it. Found animals have none.

1. In the form (posting or **Edit**), with **Lost pet** chosen, fill in **Reward (lei)**: a whole number from 1 to 10000 (`Optional. A whole number from 1 to 10000.`). Anything else shows `Reward must be a whole number between 1 and 10000 lei.`
2. Save the announcement. The card in the list, the map popup and the announcement's page show `Reward: 200 lei`.
- To remove the reward, edit the announcement and empty the field. Switching the announcement to **Found animal** hides the field and removes the reward.
- The reward is only shown; SafePaws does not handle the payment of a reward.

### Boosting an announcement (`/announcements/{id}/boost`)
A boost shows your announcement **first in the list for 7 days**, for 9.99 lei. Only the owner can boost, and only an active announcement. In this demo no real payment is made: use the test cards below.

1. Open your announcement and click **Boost for 7 days · 9.99 lei**. The page **Boost your announcement** opens, with the photo, `7 days at the top of the list` and `9.99 lei`.
2. Fill in **Card number**, **Expiry (MM/YY)** and **CVC** with one of the demo cards. **Holder name** is already filled in with your display name; you can change it to any name.
3. Optionally fill in **Email (optional, for receiving a confirmation only)**: the confirmation email goes there (see **Confirmation emails (Mailpit)** below).
4. Click **Pay 9.99 lei**. After `Payment successful` and `Boosted until <date>.`, click **Back to announcement**. The announcement now has the `Boosted` badge.

Demo cards (from `V10`, also listed on the checkout pages):

| Card number | Expiry | CVC | What happens |
|---|---|---|---|
| `4242 4242 4242 4242` | 12/30 | `123` | The payment works. |
| `4000 0000 0000 9995` | 12/30 | `123` | `Insufficient funds.` (the card has only 5 lei) |
| `4000 0000 0000 0002` | 12/30 | `123` | `The card was declined.` (always) |
| `4000 0000 0000 0069` | 12/25 | `123` | `The card has expired.` |

- Any other number, a wrong expiry or a wrong CVC shows `Card details are invalid.` Nothing is paid when the payment fails.
- Boosted announcements come first in the list, whatever the sorting; inside the boosted group and the others, the chosen sorting still applies. After 7 days the announcement goes back to its normal place by itself.
- A boost counts only while the announcement is active: a resolved announcement is not shown first, even before its 7 days end. If it is marked active again in time, the boost goes on until its end date.
- While a boost is running, the announcement cannot be boosted again. A new boost can be bought once the last one has ended, and lasts 7 days from the new payment.
- Opening the boost page of an announcement that is not yours shows `You can only boost your own announcements.`; for a resolved one, `Only active announcements can be boosted.`; for one whose boost is still running, `This announcement is already boosted.`

### Sharing an announcement
**Share** is on the page of every active announcement, also without an account.
- On a phone with a share menu (for example Android or iPhone), it opens the phone's own menu, so you can pick any app.
- Elsewhere it opens a small menu: **WhatsApp**, **Facebook** and **Copy link** (`Link copied.`).
- The shared link opens the announcement's page.

### Editing an announcement (`/announcements/{id}/edit`)
Only the owner can edit an announcement.

1. Open your announcement and click **Edit**. The page **Edit announcement** opens with the form already filled in.
2. Change what you need. The fields and their rules are the same as when posting (see **Post an announcement**); the map shows the current location, and clicking it moves the pin.
3. Optionally choose more photos. They are added to the ones the announcement already has, up to 5 in total (the form says how many it already has); photos cannot be removed here.
4. Click **Save changes**. The button stays disabled until you change something. After `Your changes were saved.` the announcement opens again with the new details.
- **Cancel**, next to **Save changes**, goes back to the announcement without saving anything.
- The status does not change here: use **Mark as resolved** / **Mark as active** on the announcement's page.
- Opening the edit page of an announcement that is not yours shows `You can only change your own announcements.`, and the form stays locked. Without an account, the page takes you to the login page first.
- If the changes were saved but the photos failed, the form says so; fix or remove the photos and click **Save changes** again.

### Sending a message
Messages let people talk about an announcement without a public phone number. A conversation is always between the owner of the announcement and one other person.

1. On an announcement that is not yours, click **Send a message**. If you are not logged in, this takes you to the login page, and after logging in the conversation opens.
2. The conversation page opens (`Conversation about Mitzi`, or the species, `Conversation about Cat`, when the announcement has no name). Type your message (up to 1000 characters; the counter shows how many you used) and press **Enter** or click **Send message**. **Shift+Enter** starts a new line (`Enter to send, Shift+Enter for a new line`). It is sent exactly as you wrote it.
3. Your messages are on one side, the other person's on the other, oldest at the top. The page opens at the newest message and moves to a new one when it arrives, but stays where you are while you read older ones. It checks for new messages every 30 seconds, so an answer can take up to half a minute to appear.

The owner cannot start a conversation: they answer the people who wrote to them, from the **Messages** page.

- **Messages** (`/messages`, in the header): all your conversations, the one with the newest message first. Each one shows the pet name (or the species), the other person, the last message (`You: ` when you sent it), its date and how many new messages it has (`1 new message`). Click a conversation to open it. With no conversations, the page says `No conversations yet.`
- The number next to **Messages** in the header is how many messages you have not read yet. It is updated every 30 seconds, and right away when you open a conversation, which marks its messages as read.
- If sending fails, the page says `Could not send your message. Please try again.` and keeps your text.

### Adding a sighting ("I saw it here")
For a **lost** pet, anyone can tell the owner where they saw it. The sightings form a trail on the announcement's map.

- On the announcement's page, the **Location** map shows where the pet was lost and every sighting, joined by a line in the order the pet was seen. Click a sighting to see when it was seen, the note and `Added by <name>.` Without sightings, the page says `No one has reported seeing it yet.`
- Found animals have no sightings, and a resolved lost pet keeps its trail but takes no new sightings.

1. Open an active lost pet announcement. If you are not logged in, click **I saw it here** to log in; you are brought back to the announcement.
2. Click on the map where you saw the pet (`Click on the map where you saw it.`). A form **I saw it here** opens under the map.
3. Fill in **When did you see it?** (now by default; it cannot be in the future or before the pet was lost) and, optionally, a **Note** (up to 500 characters).
4. Click **Add sighting** (or **Cancel**). After `Thank you, the sighting was added.` the new point is on the trail.
- **Delete** in a sighting's popup removes it. It is shown to the person who added the sighting and to the owner of the announcement.

### Getting notifications for your area
You can be told about every new lost or found announcement posted near you. You need to be logged in.

**Choose your area**
1. Click the bell in the header, then **Notification settings** (or **Choose your area** when you have none yet).
2. Click on the map to choose the center (`Click on the map to choose the center of your area.`). If you allow your location, the map starts around you.
3. Choose the **Radius**: 1, 2, 5, 10 or 20 km. The circle on the map shows the area.
4. Click **Save area**. The page says `Your area was saved.`
- The page shows your saved area when you open it. To change it, click another place or choose another radius, then **Save area**.
- **Remove area** stops new notifications. The ones you already have stay.

**Read your notifications**
- The number on the bell is how many you have not read. It is checked every 30 seconds.
- Click the bell to see them, newest first: for example **Lost cat**, the pet name when there is one, the area and the date. The unread ones are bold.
- Click a notification to mark it as read and open the announcement. **Mark all as read** marks all of them.
- With none, the list says `You have no notifications yet.`
- **See all**, under the bell, opens the **Notifications** page (`/notifications`): all your notifications (the last 50), newest first, each one marked **Read** or **Unread**. **All** and **Unread** filter the list. Click one to mark it as read and open the announcement. **Back to announcements** leaves the page.

You get no notification for your own announcements, or for an announcement without a location on the map. Notifications exist only in the app: there are no emails or push notifications.

### The poster
A one-page A4 PDF to print and put up in the area: a large LOST or FOUND label, a question as the title ("Have you seen Luna?", "Is this your cat?"), the photo, the details, the contact and a QR code. Scanning the QR code with a phone opens the announcement in SafePaws, so people always see if it is still active. A resolved announcement's poster says that the pet is back home (or back with its family, for a found animal).

### Your profile (`/profile`)
Click your name in the header, then **Profile**. The page **My profile** has three parts:

- **Your details:** your **Email** (it cannot be changed: the field is read-only, and the pointer shows a "not allowed" sign over it) and your **Display name**. Change the name (2 to 50 characters) and click **Save changes**; the page says `Name updated.` and the header shows the new name.
- **Change password:** fill in **Current password**, **New password** (the same rules as when registering, with the same checklist that ticks each rule as you type) and **Confirm new password**, then click **Change password**. The page says `Password changed.` A wrong current password shows `Current password is incorrect.`, and a new password equal to the current one shows `New password must be different from the current password.` You stay logged in; the next login uses the new password.
- **My announcements:** all the announcements you posted, active and resolved, newest first, with the photo, the area, the type, the status and the date. Click one to open it. **Create announcement** opens the form; without announcements the page says `You have no announcements yet.`

### Ordering a SafePaws Tag (`/tag`, `/tag/checkout`)
A SafePaws Tag is a collar tag with your pet's name and a QR code. Open it from **Get a SafePaws Tag** on the **Support our platform** page, or at `/tag`. In this demo no real payment is made and no tag is sent.

1. On **SafePaws Tag**, type the **Pet name** (up to 12 characters, free) and choose the **Shape** and the **Color**. The preview shows the tag, and the price updates:
   - 29 lei per tag, with the name, the **Round** shape and the **Silver** color included.
   - **Bone** or **Heart**: +5 lei. **Pink** or **Turquoise**: +4 lei. **Gold**: +8 lei.
   - Shipping is 15 lei per order, added at checkout.
2. Choose the **Quantity** (1 to 5) and click **Buy one!**. You need to be logged in: without an account you go to the login page first, and then back to the checkout.
3. On **Checkout**, fill in **Delivery**: **Full name** (already filled in with your display name), optionally **Email (optional, for receiving a confirmation only)**, **Phone** (a mobile number like `0712345678`), **Address**, **City**, **County** and **Postal code** (6 digits). **Change** in the summary goes back to the tag.
4. Choose the **Payment**:
   - **Card:** use a demo card from **Boosting an announcement** above (the same 4 cards). **Holder name** is already filled in with your display name.
   - **Cash on delivery** (+5 lei): you pay the courier when the tag arrives.
5. Click **Place order · <total> lei**. The page says `Order SP-2026-0001 placed`, the total, how you pay and `Estimated delivery: 3–5 working days.`, with **Back to announcements**.

For example, 2 gold heart tags paid by card cost (29 + 5 + 8) × 2 + 15 = 99 lei.

### Confirmation emails (Mailpit)
A boost and a tag order send a confirmation email when you fill in the optional email. Locally, the emails do not leave your computer: they are caught by **Mailpit**, which `docker compose up -d` starts next to the database.
- Open `http://localhost:8025` to see them.
- The boost email says until when the announcement is boosted, the payment (9.99 lei, the last 4 digits of the card) and has a link to the announcement.
- The tag email lists the order number, the tags, the prices, how you pay and the delivery address.
- Every email ends with `This is a demo. No real payment was made.`
- If Mailpit is not running, the payment or the order still works; only the email is not sent.

### About and Support
- **About** (`/about`, in the footer): what SafePaws is, the numbers (pets reunited, lost pets being searched for, found pets waiting for their owner, sightings reported, neighbours on SafePaws), how it works and the team. **See the announcements** goes back to the list.
- **Support our platform** (`/support`, in the footer): what the money would be used for (servers, posters, shelters) and the **10 lei**, **25 lei** and **50 lei** buttons. Choosing an amount opens a card form under the buttons (**Holder name** is filled in with your display name when you are logged in; any card in the right format works). **Donate <amount> lei** shows `Thank you for your donation of <amount> lei! This is a demo, so no money was taken.` Nothing is sent to the backend and no money is taken. The page also links to the SafePaws Tag.
- On a wide screen, partner banners are shown on both sides of the page. The partners are fictional.

---

## 1. Prerequisites
- **Java:** JDK 21 (Required by `pom.xml` and CI)
- **Node.js:** Node.js 22.22.3+ or 24.15.0+ and npm
- **Database / Containers:** Docker Desktop & Docker Compose (or PostgreSQL 17)
- **Git**

---

## 2. Local Setup

### Database (Docker)
PostgreSQL 17 and Mailpit (which catches the confirmation emails, see **Confirmation emails (Mailpit)** above) run containerized via Docker Compose.

1. Create your local environment file from the template:
   ```bash
   cp .env.example .env
   ```
   > **Note:** `.env` is ignored by Git and must never be committed.

2. Start the PostgreSQL and Mailpit containers:
   ```bash
   docker compose up -d
   ```

3. Confirm that the container is healthy:
   ```bash
   docker compose ps
   ```
   *(The `STATUS` column should indicate `healthy`).*

#### Troubleshooting & Database Commands
- **Port Conflict (Port 5432 in use):** If a local PostgreSQL instance is already running on port 5432, update `DB_PORT=5433` in your `.env` file before starting the container.
- **Stop Database (Retain Data):**
  ```bash
  docker compose down
  ```
- **Full Database Reset (Wipe Data & Re-run Migrations):**
  ```bash
  docker compose down -v
  ```

---

### Backend (Spring Boot)
1. Navigate to the backend directory:
   ```bash
   cd backend
   ```

2. The application configuration (`src/main/resources/application.properties`) automatically imports database credentials from the root `.env` file (`DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`) and the login token secret `JWT_SECRET`. `JWT_SECRET` is required and needs at least 32 characters: without it, or with a shorter one, the backend does not start. If your `.env` is older than the login feature, copy the `JWT_SECRET` line from `.env.example` (see `backend/README.md`). Optional environment variables:
   - `CORS_ALLOWED_ORIGINS`: Comma-separated list of allowed frontend origins (defaults to `http://localhost:4200`).
   - `FRONTEND_URL`: The frontend address used in the poster QR code and in the link of the boost email (defaults to `http://localhost:4200`).
   - `MAIL_HOST`, `MAIL_PORT`: where the emails are sent (defaults to `localhost` and `1025`, the Mailpit container). The Mailpit web page is `http://localhost:8025`.

3. Run the application:
   ```bash
   ./mvnw spring-boot:run
   ```
   *(Flyway runs automatically on startup to validate the schema and seed initial test data).*

4. **API & Documentation Endpoints:**
   - Base API URL: `http://localhost:8080`
   - Swagger UI: `http://localhost:8080/swagger-ui.html` (public, no login needed). To call the endpoints that need a token, log in with `POST /auth/login`, click **Authorize** and paste the `token`.
   - OpenAPI 3 Spec (JSON): `http://localhost:8080/v3/api-docs`
   - Ready-made requests with the demo accounts: `backend/auth.http` (accounts, announcements, messages, sightings, notifications, profile, statistics, boosts and tag orders)

---

### Frontend (Angular)
1. Navigate to the frontend directory:
   ```bash
   cd frontend
   ```

2. Install dependencies:
   ```bash
   npm install
   ```

3. Start the local development server:
   ```bash
   npm start
   ```
   *(Calls the Spring Boot REST API on port `8080` of the same host the page was opened from, so `http://localhost:8080` on the laptop; requires the backend to be running).*

4. Access the web interface at `http://localhost:4200`.

---

### Opening the app from a phone
The phone must be on the same Wi-Fi as the laptop (or connect the laptop to the phone's hotspot if the network blocks devices from seeing each other).

1. Find the laptop IP, for example `ipconfig getifaddr en0` on macOS (`192.168.1.23`).
2. In `.env`, set:
   ```
   FRONTEND_URL=http://192.168.1.23:4200
   CORS_ALLOWED_ORIGINS=http://localhost:4200,http://192.168.1.23:4200
   ```
   and restart the backend. Keep the IP only in `.env`, never in `.env.example`.
3. Start the frontend so other devices can reach it:
   ```bash
   npm start -- --host 0.0.0.0
   ```
4. Open `http://192.168.1.23:4200` on the phone. Posters downloaded now have a QR code that the phone can open.

Browsers only give the location on HTTPS or `localhost`, so the radius filter and **Closest first** don't work from a phone over `http://`. Use them on the laptop.

---

### Before a demo
Run `docker compose down -v`, then `docker compose up -d` and start the backend shortly before the demo. The demo data is created again with recent dates, and anything added by hand is removed.

---

## 3. Running Automated Tests & Coverage

SafePaws enforces a strict **>= 70%** code coverage requirement across both backend and frontend.

### Backend Tests (JUnit 5, Mockito, Testcontainers)
Requires Docker running for PostgreSQL Testcontainers integration:
```bash
cd backend
./mvnw verify
```
- Executes slice tests (`@WebMvcTest`), unit tests with Mockito, and database tests with Testcontainers.
- Generates the JaCoCo coverage report under `backend/target/site/jacoco/index.html`.
- Fails the build if instruction coverage falls below 70%.

### Frontend Tests (Vitest, jsdom)
```bash
cd frontend
npm run test:coverage
```
- Executes unit specs with Vitest without requiring a browser.
- Fails the build if statements, branches, functions, or lines are under 70%.