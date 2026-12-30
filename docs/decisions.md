# Architecture Decision Log (ADR)

This document records the architectural, technological, and procedural decisions made for SafePaws.

---

## ADR 001: Backend Architecture — Java & Spring Boot
- **Status:** Accepted
- **Context:** The application needs a robust, scalable backend framework with strong typing, dependency injection, and native relational database support.
- **Decision:** Use Java 21 (LTS) with Spring Boot 4.1 (Spring Web for the REST API, Spring Data JPA, Bean Validation).
- **Consequences:** Reliable enterprise ecosystem with mature tooling; requires strict modular layering (Controller, Service, Repository).

---

## ADR 002: Frontend Architecture — Angular
- **Status:** Accepted
- **Context:** SafePaws requires an opinionated Single Page Application (SPA) architecture with modular organization and strong TypeScript integration.
- **Decision:** Use Angular as the client-side framework.
- **Consequences:** Provides standardized routing, reactive forms, and HTTP services; enforces consistent TypeScript typing across all components.

---

## ADR 003: Database Engine — PostgreSQL
- **Status:** Accepted
- **Context:** SafePaws stores structured relational entities (announcements with embedded location attributes, and photo attachments) requiring ACID compliance and schema enforcement.
- **Decision:** Use PostgreSQL 17 as the relational database engine, with the schema managed by Flyway migrations (`backend/src/main/resources/db/migration`). The schema has two tables:
  - `announcement` — one lost or found report. The location is stored as columns on this table: `area` (required text, "Neighborhood, City") and the optional `latitude` / `longitude` pair, which must be set together. The reporter's contact details (`contact_name`, `contact_phone`) are also columns here; there is no users table.
  - `photo` — the images of an announcement (`announcement_id` foreign key with `ON DELETE CASCADE`), at most one with `is_main = true` per announcement. See ADR 007.
- **Consequences:** Solid transaction guarantees, performant indexing, and native compatibility with Spring Data JPA and Hibernate. Users or separate locations would need new tables in a new migration. *(Since DEMO 2 the schema also has `users` (V6, ADR 014), `message` and `sighting` (V7) and `notification` (V9), and since DEMO 3 `demo_card`, `tag_order` and `payment` (V10); see `database.md`.)*

---

## ADR 004: Development Tooling & IDE Standardization
- **Status:** Accepted
- **Context:** Ensure team consistency and avoid tooling discrepancies across different operating systems.
- **Decision:**
  - Backend: IntelliJ IDEA
  - Frontend: Visual Studio Code
- **Consequences:** Standardized formatting: `Ctrl+Alt+L` / `Cmd+Option+L` in IntelliJ for the backend, and Prettier (`frontend/.prettierrc`, `npm run format` and `npm run format:check`) for the frontend. See `workflow.md`.

---

## ADR 005: Quality Assurance — Minimum 70% Test Coverage
- **Status:** Accepted
- **Context:** Ensure code reliability and prevent regressions across sprint deliverables.
- **Decision:** Enforce a minimum 70% automated test coverage requirement on PRs (JUnit 5, Mockito and Testcontainers with JaCoCo for the backend, Vitest for the frontend), checked by GitHub Actions on every pull request.
- **Consequences:** PRs that lower test coverage below the threshold will not be merged. The frontend report includes every file in `src/app`, so a page without tests counts as 0% instead of being left out.

---

## ADR 006: Version Control & Project Management Protocol
- **Status:** Accepted
- **Context:** Coordinate distributed contributions cleanly between Trello and GitHub.
- **Decision:** Link Trello cards to GitHub feature branches (`feature/`, `fix/`, `docs/`, `test/`, `chore/`) with a strict PR review process requiring at least 1 peer approval.
- **Consequences:** Clean Git history, isolated changes, and traceable feature delivery.

---

## ADR 007: Photo Storage — Images in the Database
- **Status:** Accepted
- **Context:** Announcements need one or more photos, which have to be uploaded, shown on the cards and map popups, and printed on the poster.
- **Decision:** Store the image bytes in PostgreSQL, in the `photo.data` column (`BYTEA`), not on disk or in an external storage service.
  - Only `image/jpeg` and `image/png` are accepted (database `CHECK` constraint, plus a magic-byte check in `PhotoService`), max 5 MB per file and 30 MB per request (`application.properties`), and at most 5 photos per announcement (`PhotoService`, counting the photos it already has).
  - The first photo uploaded to an announcement without a main photo becomes the main one; a partial unique index (`uq_photo_main_per_announcement`) allows at most one main photo per announcement.
  - Lists never load the bytes: `PhotoRepository.findMetadataByAnnouncementIds` selects only the metadata (`PhotoMetadata`) for all listed announcements in one query, and responses link to each image as `/photos/{id}`. `GET /photos/{id}` returns the bytes with the stored content type.
  - Demo photos are loaded by the Java Flyway migration `V4__Seed_demo_photos.java` from `backend/src/main/resources/db/demo-photos/`.
- **Rationale:** Per `database.md`: storing images in the database keeps the development setup portable, makes a container reset (`docker compose down -v`) reset the photos too, and keeps migrations self-contained.
- **Consequences:** No file storage to configure and no files that can get out of sync with the rows; deleting an announcement deletes its photos (`ON DELETE CASCADE`). The database grows with every image, and every image request goes through the backend and the database. To limit this, `GET /photos/{id}` sends `Cache-Control: max-age=86400`, so the browser keeps a photo for a day (a photo never changes once uploaded), and the 5-photo limit keeps one announcement at most 25 MB.

---

## ADR 008: Search — Case- and Diacritic-Insensitive Text Filters
- **Status:** Accepted
- **Context:** `GET /announcements` filters by `color`, `breed` and `area` with free text. Romanian names are often typed without diacritics (`Manastur` for `Mănăștur`).
- **Decision:** Match the text filters as a "contains" that ignores case and diacritics, in the database:
  - `V3__search_support.sql` enables PostgreSQL's `unaccent` extension.
  - `AnnouncementSpecifications.contains` builds `unaccent(lower(column)) LIKE unaccent(lower('%text%'))` for each text filter that was sent. `%`, `_` and `\` typed by the user are escaped, so they match literally.
  - Blank text counts as not sent and spaces at the ends are removed (`AnnouncementFilter`). Filters combine with AND.
  - Only case and accents are ignored, so different spellings stay different: `grey` finds `Grey` and `dark grey`, but not `Gray`.
- **Rationale:** From `V3__search_support.sql`: the search should ignore diacritics, so "Manastur" also finds "Mănăștur". Doing it in the database query keeps the text filters in the same query as the other filters, without extra columns to keep in sync.
- **Consequences:** Users find announcements however they type the diacritics, including the older cedilla letters (`ş`, `ţ`), which `SearchSupportMigrationTest` checks. `unaccent` is `STABLE`, not `IMMUTABLE`, so it cannot be used directly in an index and the text filters scan the table (acceptable at the current data size, per `decisions/matei-decisions.md`). Different spellings of a word (`grey` / `gray`) are not treated as equal.

---

## ADR 009: Maps — Leaflet with OpenStreetMap
- **Status:** Accepted
- **Context:** The form needs a map to pick where a pet was lost or found, and the `/map` page shows a pin for each announcement.
- **Decision:** Use Leaflet (1.9.4) with OpenStreetMap tiles, wrapped in one reusable component, `<app-map>` (`frontend/src/app/components/map`).
- **Rationale:** From `decisions/luca-decisions.md`: it is free and needs no API key, so there is no key to hide or to pay for (chosen over Google Maps).
- **Consequences:** No account or billing setup. The map page is lazy-loaded so Leaflet is not part of the initial bundle, and Leaflet's marker images are copied by `angular.json` so the default pins show in the Angular build.

---

## ADR 010: No User Accounts in DEMO 1
- **Status:** Superseded by ADR 014
- **Context:** The course asks that the first features delivered are the ones that bring the most value to the client, and states that user management does not count as a useful feature at this stage.
- **Decision:** DEMO 1 has no accounts and no authentication. Every page and endpoint is public, including `PATCH /announcements/{id}/status`, and the reporter's name and phone are stored on the announcement.
- **Consequences:** Anyone can post, and anyone can mark any announcement as resolved or active. The contact phone is visible on the details page and the poster. User accounts, messaging without a public phone number and notifications are planned for DEMO 2 (12 Dec), and will need a users table in a new migration (ADR 003).

---

## ADR 011: Printable Poster — Server-Generated PDF with a QR Code
- **Status:** Accepted
- **Context:** A lost pet is often found by people who never open the app, so an announcement should also exist on paper, near where the pet was lost, and lead back to the online announcement.
- **Decision:** The backend generates a one-page A4 PDF for each announcement on request (`GET /announcements/{id}/poster`):
  - OpenPDF draws the page (`PosterService`), with the DejaVu Sans fonts from `backend/src/main/resources/fonts/` for the Romanian letters.
  - ZXing makes the QR code (`QrCodeService`), which opens the announcement's details page at `FRONTEND_URL` + `/announcements/{id}`.
  - The poster uses the app's colors and date format, and is generated again on every request, so it always shows the current status.
- **Rationale:** Generating it on the server gives the same poster on every device and browser, and needs no PDF library in the frontend.
- **Consequences:** The QR code only works from a phone if `FRONTEND_URL` is an address the phone can open (the laptop IP during the demo). Long texts are cut so the poster always fits on one page; the full text is on the details page.

---

## ADR 012: Frontend Styling — CSS Variables
- **Status:** Accepted
- **Context:** Each component had its own hard-coded colors, so the same green was written in many places and near-identical greys had appeared.
- **Decision:** Every color, shadow and corner radius is a CSS variable in `frontend/src/styles.css`, named by its role (`--color-primary`, `--color-text-muted`, `--color-error`, `--radius-control`...). Components only use `var(...)`. Dates use one format (`DATE_FORMAT` in `shared/date-format.ts`), and types and species are shown with `TYPE_LABELS` and `SPECIES_LABELS`.
  - Since the code cleanup, the pieces every page has are also styled once in `styles.css`: the page title (`.page-heading`), the buttons (`.button`, `.button-secondary`, `.button-danger`), the form fields and their errors and hints, the messages (`.status-message`, `.empty-state`, `.error-message`, `.success-message`), `.panel`, `.back-link` and `.photo-label`. A page only sets their spacing.
- **Rationale:** From `decisions/vanessza-decisions.md`: one place to change the look of the app, and the same meaning always has the same color (`--color-error` stays separate from `--color-lost`, although both are red today). The shared classes do the same for the shapes: a button or an error looks the same on every page.
- **Consequences:** A new color is added as a variable first, and a new page uses the shared classes before writing its own. A shared class name must not be reused for something else in a component (the bell's list uses `.dropdown`, not `.panel`). The `anyComponentStyle` warning budget in `angular.json` is 6 kB instead of 4 kB, because variable names are longer than hex codes.

---

## ADR 013: Configuration — Environment Variables and Phone Access
- **Status:** Accepted
- **Context:** The app has to run on every team member's laptop, and during the demo it has to be opened from a phone on the same Wi-Fi (to scan a poster and call a contact).
- **Decision:**
  - Everything that differs between machines is read from `.env` (ignored by Git, with a template in `.env.example`): the database settings, `JWT_SECRET` (required, at least 32 characters, ADR 014), `CORS_ALLOWED_ORIGINS` (the frontend addresses allowed to call the API), `FRONTEND_URL` (the address in the poster QR code and in the boost email link) and `MAIL_HOST` / `MAIL_PORT` (the SMTP server for the confirmation emails, Mailpit by default). `CORS_ALLOWED_ORIGINS` and `FRONTEND_URL` default to `http://localhost:4200`.
  - The frontend calls the backend on port 8080 of the host it was opened from (`window.location.hostname`), so the same build works from `localhost` and from the laptop IP.
- **Consequences:** Opening the app from a phone only needs the laptop IP in `.env` and `npm start -- --host 0.0.0.0` (see `usage-guide.md`). Browsers only give the location on HTTPS or `localhost`, so the distance filters only work on the laptop.

---

## ADR 014: User Accounts — Login with JWT
- **Status:** Accepted
- **Context:** DEMO 2 adds user accounts (ADR 010 ends here): only the author of an announcement may edit it or change its status, and the next features (messages, notifications, sightings) need to know who the user is. The frontend (Angular) and the backend (Spring Boot) run on different ports and are also opened from a phone, so the login has to work across origins.
- **Decision:**
  - Users log in with email and password and receive a **JWT**, signed with HS256 using the secret from `JWT_SECRET` (`.env`), at least 32 characters (the backend does not start with a shorter one). The frontend sends it in the `Authorization: Bearer <token>` header. The token is valid for **24 hours**; there is no refresh token, so after it expires the user logs in again.
  - Passwords are stored only as BCrypt hashes. A password needs **at least 8 characters, one uppercase letter, one digit and one special character**, and at most 72 characters (the BCrypt limit).
  - Reading stays public: the list, the map, the details page, photos and posters work without an account. Registering and logging in are public too. Posting, editing, uploading photos and changing the status need a token, and only the owner of an announcement may change it.
  - Every announcement belongs to a user. The existing announcements are given to three demo accounts (`V6`), and after that the owner is required (`V8`).
- **Consequences:** The server keeps no sessions, so restarting the backend does not log anyone out. A token cannot be revoked before it expires: logging out only deletes it from the browser. Changing `JWT_SECRET` logs everyone out. The contact name and phone stay on the announcement; since `V9` the phone is optional, so an owner can be reached only through messages (ADR 015). The endpoints and errors are listed in `decisions/vanessza-decisions.md`.

---

## ADR 015: Messages and Notifications — In the App, Checked Every 30 Seconds
- **Status:** Accepted
- **Context:** Users can now write to each other about an announcement without sharing a phone number, and get notified when a new announcement is posted in their area. The frontend has to find out about new messages and notifications while the user has the app open.
- **Decision:**
  - Messages and notifications exist only in the app: they send no emails and no push notifications. (The only emails of the app are the optional confirmations of a boost or a tag order.)
  - The frontend asks the backend for the number of unread messages every **30 seconds** (polling), and right after a conversation is opened; an open conversation reloads its messages at the same interval. The number of unread notifications is asked for at the same interval, and right after one or all of them are marked as read.
  - We do not use WebSockets: polling needs no extra library or server configuration, and works with the JWT login from ADR 014 as it is.
- **Consequences:** A new message or notification can appear up to 30 seconds late, which is acceptable for lost and found pets. Every open tab sends a few small requests per minute. Users only find out about new messages when they open the app. If faster delivery is needed later, the polling can be replaced with WebSockets without changing the endpoints.

---

## ADR 016: Errors and Shared Rules — One Format, Written Once
- **Status:** Accepted
- **Context:** By DEMO 3 the same rules (the password, the display name, the email, the coordinates) were written separately in several requests and in several pages, with small differences: a value could be accepted on one form and refused on another. Services also reported errors in different ways, so the frontend could not show them the same way everywhere.
- **Decision:**
  - Every error answer has the same JSON body (`ErrorResponse`: status, name, message, field errors, time), built by `GlobalExceptionHandler`; the `401` for a missing token is written by `SecurityConfig` with the same body.
  - Services throw one of the `ApiException` subclasses (`NotFoundException`, `ForbiddenException`, `BadRequestException`, `InvalidRequestException` with field errors, `UnauthorizedException`, `PaymentException`...), each with its HTTP status, never `ResponseStatusException`. The logged-in user always comes from `CurrentUserService`.
  - A rule used by more than one request is written once in `validation/` (`PasswordRules`, `DisplayNameRules`, `EmailRules`, `CoordinateRules`), with its limits and its messages. The frontend has the same rules in `shared/account-rules.ts`, and shows the backend's field errors under their fields (`showFieldErrors`).
- **Rationale:** One place to change a rule, and the same value is accepted or refused everywhere: at register and on the profile, in the form and in the API. The error format is in `api.md` (section 4).
- **Consequences:** A new rule shared by two requests goes into `validation/` and, if a page checks it too, into `shared/account-rules.ts` with the same limits and messages. A new error is a new `ApiException` subclass or one of the existing ones, not a new format. The rules that only one request uses stay on that request.