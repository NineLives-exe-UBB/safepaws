# Usage & Setup Guide

This guide has two parts: how to use the app (section 0), and how to set it up and test it locally (sections 1 to 3).

## 0. Using SafePaws

Open `http://localhost:4200` (see section 2 to start it). The header has **Announcements** and **Map**, plus **Log in** and **Register** when you are not logged in. Once you are logged in it shows **Messages** (with the number of unread messages), **Post announcement**, your display name and **Log out** instead. On a phone the header takes two rows: the brand and **Log out** on top, the links below (**Post** instead of **Post announcement**, and without your display name).

Reading is public: the list, the map, an announcement's page, its sightings and the posters work without an account. Posting, editing and resolving an announcement, sending messages and adding sightings need you to be logged in. For a local demo you can use the demo accounts in the root `README.md` (for example `ana@safepaws.dev` / `SafePaws1!`).

### Creating an account (`/register`)
1. Click **Register** in the header (or **Create an account** on the login page).
2. Enter your **email address**, a **display name** (shown in the header) and a **password**. The password needs at least 8 characters, one uppercase letter, one digit and one special character (anything that is not a letter or a digit); the checklist under the field ticks each rule as you type. The maximum is 72 bytes, so about 72 characters without diacritics.
3. Enter the password again in **Confirm password**. If they differ, the form says `Passwords do not match.`
4. Click **Create account**. You are logged in straight away and taken back to the page you came from (or to the announcements list).
- If the email already has an account (capital letters do not matter), the form says `This email address is already registered.`
- Your email is saved in lowercase, without spaces at the ends. The display name must be at most 50 characters.

### Logging in (`/login`)
1. Click **Log in** in the header.
2. Enter your **email address** and **password**, and click **Log in**.
3. You are taken back to the page you came from (or to the announcements list). Your display name appears in the header.
- A wrong email or password shows `Invalid email or password.` The message is the same for both, so it does not reveal which emails have an account.
- You stay logged in for **24 hours**, also after closing the browser (the session is kept in the browser's local storage). After that you are sent to the login page and brought back to the page you were on once you log in again.
- **Log out** in the header logs you out on this browser.
- While you are logged in, `/login` and `/register` take you to the announcements list.

### Your announcements
- An announcement you post is yours.
- Only you can edit it, mark it resolved or active and add photos to it. **Edit** and **Mark as resolved** / **Mark as active** are shown only to the owner; everyone else sees **Send a message** instead.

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
- The filter bar works like the one on the list, and the same filters give the same announcements. Announcements without a location are counted in a note above the map.

### Post an announcement (`/announcements/new`)
You need to be logged in: the **Post announcement** link only appears in the header after you log in, and opening `/announcements/new` without an account takes you to the login page, then back to the form.

1. Choose **Lost pet** or **Found animal**, and the **Species** (required).
2. Optionally add the pet name, breed, color and distinctive marks.
3. Enter the **date and time** (not in the future) and the **area**, then click the map to **pinpoint the location** (all required). If you allow your location, the map starts around you.
4. Enter **your name** (required) and, optionally, a **phone number** (7–15 digits, optionally starting with `+`). Without a phone, people can reach you only through messages.
5. Optionally choose photos (JPG or PNG, max 5 MB each). The first one becomes the main photo; **Remove** takes a photo out.
6. Click **Submit announcement**. The form is locked while it is being sent. After the success message, the new announcement opens. If the announcement was created but the photos failed, fix or remove the photos and submit again: only the photos are sent again.

### View an announcement (`/announcements/{id}`)
- Opened by clicking a card in the list, **View details** on a map pin, or the QR code on a poster.
- Shows the photos (click a thumbnail to see another one), the details that were filled in, the date it was lost or found, the area and when it was posted.
- **Contact:** the name and the phone number, when there is one. On a phone, tap the number to call.
- **Send a message:** shown to everyone except the owner; see **Sending a message** below.
- **Location:** a small map with the pin, when the announcement has one. For a lost pet it also shows the sightings (see **Adding a sighting** below).
- **Download poster:** the printable PDF poster.
- **Edit:** only for the owner; see **Editing an announcement** below.
- **Mark as resolved:** only for the owner, when the pet is back home. The announcement gets a **Resolved** badge and a grey photo, and leaves the default list. **Mark as active** reverts it.
- A link to an announcement that does not exist shows `Announcement not found`, with a link back to the list.

### Editing an announcement (`/announcements/{id}/edit`)
Only the owner can edit an announcement.

1. Open your announcement and click **Edit**. The page **Edit announcement** opens with the form already filled in.
2. Change what you need. The fields and their rules are the same as when posting (see **Post an announcement**); the map shows the current location, and clicking it moves the pin.
3. Optionally choose more photos. They are added to the ones the announcement already has; photos cannot be removed here.
4. Click **Save changes**. After `Your changes were saved.` the announcement opens again with the new details.
- The status does not change here: use **Mark as resolved** / **Mark as active** on the announcement's page.
- Opening the edit page of an announcement that is not yours shows `You can only change your own announcements.`, and the form stays locked. Without an account, the page takes you to the login page first.
- If the changes were saved but the photos failed, the form says so; fix or remove the photos and click **Save changes** again.

### Sending a message
Messages let people talk about an announcement without a public phone number. A conversation is always between the owner of the announcement and one other person.

1. On an announcement that is not yours, click **Send a message**. If you are not logged in, this takes you to the login page, and after logging in the conversation opens.
2. The conversation page opens (`Conversation about Mitzi`, or the species, `Conversation about Cat`, when the announcement has no name). Type your message (up to 1000 characters; the counter shows how many you used) and click **Send message**. It is sent exactly as you wrote it.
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

You get no notification for your own announcements, or for an announcement without a location on the map. Notifications exist only in the app: there are no emails or push notifications.

### The poster
A one-page A4 PDF to print and put up in the area: a large LOST or FOUND label, a question as the title ("Have you seen Luna?", "Is this your cat?"), the photo, the details, the contact and a QR code. Scanning the QR code with a phone opens the announcement in SafePaws, so people always see if it is still active. A resolved announcement's poster says that the pet is back home (or back with its family, for a found animal).

---

## 1. Prerequisites
- **Java:** JDK 21 (Required by `pom.xml` and CI)
- **Node.js:** Node.js 22.22.3+ or 24.15.0+ and npm
- **Database / Containers:** Docker Desktop & Docker Compose (or PostgreSQL 17)
- **Git**

---

## 2. Local Setup

### Database (Docker)
PostgreSQL 17 runs containerized via Docker Compose.

1. Create your local environment file from the template:
   ```bash
   cp .env.example .env
   ```
   > **Note:** `.env` is ignored by Git and must never be committed.

2. Start the PostgreSQL container:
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
   - `FRONTEND_URL`: The frontend address used in the poster QR code (defaults to `http://localhost:4200`).

3. Run the application:
   ```bash
   ./mvnw spring-boot:run
   ```
   *(Flyway runs automatically on startup to validate the schema and seed initial test data).*

4. **API & Documentation Endpoints:**
   - Base API URL: `http://localhost:8080`
   - Swagger UI: `http://localhost:8080/swagger-ui.html` (public, no login needed). To call the endpoints that need a token, log in with `POST /auth/login`, click **Authorize** and paste the `token`.
   - OpenAPI 3 Spec (JSON): `http://localhost:8080/v3/api-docs`
   - Ready-made requests with the demo accounts: `backend/auth.http` (accounts, announcements, messages, sightings and notifications)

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