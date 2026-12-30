# System Architecture

## 1. System Overview
SafePaws is a collaborative web-based platform designed to assist pet owners and communities in tracking, reporting, and reuniting lost and found pets.

---

## 2. High-Level Architecture
The system follows a decoupled client-server multi-tier architecture:
- **Client Tier:** Angular 22 Single Page Application (SPA) communicating via RESTful JSON over HTTP. Maps use Leaflet with OpenStreetMap tiles, loaded by the browser directly from OpenStreetMap.
- **Application Tier:** Spring Boot REST API handling business logic, validation, transaction management, OpenAPI documentation, the printable PDF posters with a QR code (OpenPDF and ZXing), the demo card payments, and the confirmation emails (Spring Mail).
- **Persistence Tier:** PostgreSQL 17 database containerized via Docker Compose, managed via Spring Data JPA, Hibernate, and Flyway.
- **Email (development):** Mailpit, also started by Docker Compose, receives the confirmation emails over SMTP (port 1025) and shows them at `http://localhost:8025`. Nothing is sent to real inboxes.

---

## 3. Component Communication & Tier Architecture

The diagram below illustrates the end-to-end communication flow across all system tiers:

```mermaid
flowchart TD
    subgraph ClientTier["Client Tier (Browser)"]
        UI["Angular SPA\n(Components, Services, Reactive Forms, Leaflet map)"]
    end

    subgraph AppTier["Application Tier (Spring Boot 4.1)"]
        Controller["REST Controllers\n(Request Validation & HTTP Mapping)"]
        OpenAPI["SpringDoc OpenAPI\n(/swagger-ui.html & /v3/api-docs)"]
        Cors["CorsConfig\n(CORS Registry & Location Header)"]
        Service["Service Layer\n(Domain Business Logic & Transactions,\nPDF poster & QR code)"]
        Repo["Data Access Layer\n(Spring Data JPA / Hibernate Repositories)"]
        Hikari["HikariCP\n(JDBC Connection Pool)"]
    end

    subgraph DataTier["Persistence Tier (Docker Container)"]
        PG[("PostgreSQL 17 Database\n(announcement, photo, users, message, sighting, notification,\ndemo_card, tag_order & payment tables)")]
        Mail["Mailpit\n(SMTP 1025, web UI 8025)"]
    end

    UI -->|"HTTP / REST (JSON & Multipart)"| Controller
    UI -->|"Interactive API Docs"| OpenAPI
    Controller -.-> Cors
    Controller -->|"DTOs"| Service
    Service -->|"Entities"| Repo
    Repo -->|"SQL Operations"| Hikari
    Hikari -->|"TCP / Port 5432"| PG
    Service -->|"Confirmation emails (SMTP, after commit)"| Mail
```

---

## 4. End-to-End Data Flow Scenarios

### Scenario 1: Listing and Filtering Announcements
```mermaid
sequenceDiagram
    autonumber
    actor User
    participant Angular as Angular Client (AnnouncementSearch)
    participant Controller as AnnouncementController
    participant Service as AnnouncementService
    participant Repo as Repositories
    participant DB as PostgreSQL 17

    User->>Angular: Opens /announcements or /map (filters read from the URL)
    Angular->>Controller: GET /announcements?species=CAT&area=manastur
    Controller->>Service: findAll(AnnouncementFilter)
    Service->>Service: validate() (400 with fieldErrors if invalid)
    Service->>Repo: findAll(AnnouncementSpecifications.matching(filter), sort)
    Repo->>DB: SELECT ... FROM announcement WHERE status = 'ACTIVE' AND species = 'CAT' AND unaccent(lower(area)) LIKE ... ORDER BY event_date DESC, id DESC
    DB-->>Repo: Announcement records
    Service->>Service: If lat/lng sent: haversine distance, keep those within radiusKm, sort by distance for sort=closest
    Service->>Repo: findMetadataByAnnouncementIds(ids)
    Repo->>DB: SELECT id, announcement_id, content_type, ... FROM photo WHERE announcement_id IN (...) (no image bytes)
    DB-->>Repo: Photo metadata rows
    Service-->>Controller: List<AnnouncementSummaryResponse>
    Controller-->>Angular: 200 OK (JSON array without image bytes)
    Angular-->>User: Renders cards (list page) or pins (map page)
```

*Key Characteristics:*
- Without query parameters the backend returns only `ACTIVE` announcements, newest `eventDate` first. Filters, distance and sorting are all done by the backend; the pages show the results in the order received.
- Announcements with an active boost come first, in the chosen order, then the others. A boost counts only while the announcement is `ACTIVE` (`Announcement.isBoostedAt`).
- Raw image bytes (`BYTEA`), longer details (`breed`, `color`, `distinctiveMarks`) and contact details are omitted from `GET /announcements`. Images are loaded on demand via `/photos/{id}`.
- The list page and the map page each provide their own `AnnouncementSearch` instance, which reads the filters from the URL, asks the browser for the location when a radius or "Closest first" needs it, and calls the backend. Both show the same loading, error and empty messages through `<app-search-status>`. `AnnouncementSearch` also saves the last filters in `LastFilters` (one for the whole app), so `← Back to announcements` on a details page opens the list with the same filters. The map page hides **Sort by** (`showSort` of the filter bar), because the order does not matter on a map.

---

### Scenario 2: Uploading Announcement & Attached Photos
```mermaid
sequenceDiagram
    autonumber
    actor User
    participant Angular as Angular Client
    participant Controller as AnnouncementController
    participant PhotoController as PhotoController
    participant Service as Domain Services
    participant DB as PostgreSQL 17

    User->>Angular: Fills announcement form, picks the location on the map & selects photos
    Angular->>Controller: POST /announcements (JSON payload)
    Controller->>Service: create(requestDto)
    Service->>DB: INSERT INTO announcement (...) VALUES (...)
    DB-->>Service: Saved announcement record
    Service-->>Controller: Created entity (id=15)
    Controller-->>Angular: 201 Created (Location: /announcements/15, body: AnnouncementResponse)

    opt When photos are attached
        Angular->>PhotoController: POST /announcements/15/photos (multipart/form-data, field: files)
        PhotoController->>Service: upload(announcementId=15, files)
        Service->>DB: INSERT INTO photo (announcement_id, data, content_type, ...) VALUES (...)
        DB-->>Service: Saved photo records
        Service-->>PhotoController: List<PhotoResponse>
        PhotoController-->>Angular: 201 Created [{"id": 3, "url": "/photos/3", "isMain": true}]
    end

    Angular-->>User: Displays a success message, then opens the new announcement's details page (/announcements/15)
```

*Key Characteristics:*
- An announcement has at most 5 photos, counting the ones it already has, so editing cannot go over the limit either. Each one is a JPG or PNG up to 5 MB, checked by its content and not only by its declared type; one bad file stops the whole upload.
- The first photo of an announcement becomes its main photo. If the announcement is saved but the photos fail, submitting again only sends the photos.

---

### Scenario 3: Viewing an Announcement and Marking It as Resolved
```mermaid
sequenceDiagram
    autonumber
    actor User
    participant Angular as Angular Client (details page)
    participant Controller as AnnouncementController
    participant Service as AnnouncementService
    participant DB as PostgreSQL 17

    User->>Angular: Clicks a card, "View details" on a map pin, or scans a poster QR code
    Angular->>Controller: GET /announcements/15
    Controller->>Service: findById(15)
    Service->>DB: SELECT announcement + photo metadata
    Controller-->>Angular: 200 OK (AnnouncementResponse) or 404
    Angular-->>User: Gallery, details, contact (tel: link), map pin, Download poster

    User->>Angular: Clicks "Mark as resolved"
    Angular->>Controller: PATCH /announcements/15/status {"status": "RESOLVED"}
    Controller->>Service: updateStatus(15, RESOLVED)
    Service->>DB: UPDATE announcement SET status = 'RESOLVED'
    Controller-->>Angular: 200 OK (updated AnnouncementResponse)
    Angular-->>User: "Resolved" badge and grey photo, the announcement leaves the default list
```

*Key Characteristics:*
- The page shows the announcement returned by the backend, so the "Resolved" badge only appears once the change is saved. The button is disabled while the request is running.
- The button is shown only to the owner. The request carries the owner's token (`authInterceptor`), and the service checks the owner again (`CurrentUserService.requireOwner`, `403` for anyone else; see section 7).
- An id that is not a positive whole number shows "Announcement not found" without calling the backend.

---

### Scenario 4: Downloading a Poster
```mermaid
sequenceDiagram
    autonumber
    actor User
    participant Angular as Angular Client
    participant Controller as AnnouncementController
    participant Poster as PosterService
    participant Qr as QrCodeService
    participant DB as PostgreSQL 17

    User->>Angular: Clicks "Download poster" (card or details page)
    Angular->>Controller: GET /announcements/15/poster
    Controller->>Poster: generatePoster(15)
    Poster->>DB: Announcement + main photo bytes
    Poster->>Qr: generateQrCode(15)
    Qr-->>Poster: PNG of FRONTEND_URL/announcements/15
    Poster-->>Controller: One-page A4 PDF (OpenPDF)
    Controller-->>Angular: 200 OK (application/pdf, attachment)
    Angular-->>User: Browser downloads announcement-15-poster.pdf
```

*Key Characteristics:*
- The poster is generated on every request, so it always shows the current status (a resolved announcement gets a `RESOLVED` badge and a grey photo).
- The QR code points to `FRONTEND_URL` from `.env`, so it can be scanned from a phone only when that is the laptop's IP (see `usage-guide.md`). The address is built in one place, `FrontendLinks`, which the boost email uses too.

---

## 5. Repository & Module Structure

The project structure cleanly separates client, server, database migrations, and documentation:

```text
safepaws/
├── .github/workflows/ci.yml              # CI: tests + coverage, secret scan, migration guard
├── backend/                              # Spring Boot 4.1 (Java 21)
│   ├── src/main/java/
│   │   ├── com/ninelives/safepaws/
│   │   │   ├── controller/               # REST endpoints (Announcement, Photo, Auth, Message, Sighting, Notification, User, Boost, TagOrder and Stats controllers)
│   │   │   ├── service/                  # Business logic (AnnouncementService, PhotoService, PosterService, QrCodeService, FrontendLinks, AuthService, JwtService, CurrentUserService, MessageService, SightingService, NotificationService, GeoDistance, UserService, BoostService, DemoPaymentService, TagOrderService, StatsService, EmailService)
│   │   │   ├── repository/               # Spring Data JPA repositories, AnnouncementSpecifications (filters), PhotoMetadata
│   │   │   ├── model/                    # JPA entities (Announcement, Photo, User, Message, Sighting, Notification, DemoCard, TagOrder, Payment) and enums
│   │   │   ├── dto/                      # Request/response records, AnnouncementFilter, ErrorResponse
│   │   │   ├── exception/                # GlobalExceptionHandler and the ApiException hierarchy (NotFound, Forbidden, BadRequest, InvalidRequest, Unauthorized, Payment...)
│   │   │   ├── validation/               # Rules shared by several requests (PasswordRules, DisplayNameRules, EmailRules, CoordinateRules) and custom checks (@MaxUtf8Bytes for passwords, @WholeNumber for the notification radius and the reward, @RomanianCounty)
│   │   │   └── config/                   # CorsConfig, SecurityConfig, JwtAuthenticationFilter, PasswordConfig, OpenApiConfig
│   │   └── db/migration/                 # Java Flyway migrations (V4__Seed_demo_photos)
│   ├── src/main/resources/
│   │   ├── application.properties        # Application configuration & .env import
│   │   ├── db/migration/                 # SQL Flyway migrations (V1 to V3, V5 to V11)
│   │   ├── db/demo-photos/               # Demo images loaded by V4 (sources in SOURCES.md)
│   │   └── fonts/                        # DejaVu Sans and DejaVu Sans Bold, used by the PDF poster (Romanian diacritics)
│   └── src/test/                         # Tests mirroring src/main (JUnit 5, Mockito, Testcontainers); shared helpers in support/ (TestEntities, SecurityTestSupport)
├── frontend/                             # Angular 22 SPA
│   └── src/
│       ├── app/
│       │   ├── pages/                    # announcement-list, announcement-form (post and edit), announcement-details, map-page, login, register, messages, conversation, notifications, notification-settings, profile, boost-checkout, about, support, tag, tag-checkout, not-found
│       │   ├── components/               # header, footer, notification-bell, announcement-card, announcement-popup, announcement-badges, share-button, tag-preview, partner-banners, filter-bar, map, search-status, demo-cards
│       │   ├── services/                 # AnnouncementService, AuthService, MessageService, SightingService, NotificationService, UserService, StatsService, TagOrderService (HTTP), auth guards and interceptor, LocationService (browser location), AnnouncementSearch, LastFilters (the filters of the list, for the way back)
│       │   ├── models/                   # Types: Announcement, Photo, User, Message, Sighting, Notification, boost, payment, stats, tag prices and options, filters and labels (`kindLabel`: "Lost cat", "Found animal"), MapPin, Coordinates
│       │   ├── shared/                   # The account rules (display name, password, email), withFullStop, backendErrorMessage and showFieldErrors (backend messages), the card form helpers, DATE_FORMAT and toDateTimeInputValue (dates), routeId and the route reuse rule, the Leaflet icon helper, the styles of the login and register pages
│       │   └── testing/                  # Test helpers: the test announcements (fixtures.ts) and fakeToken
│       ├── environments/                 # Backend API base URL (same host the page was opened from, port 8080)
│       └── styles.css                    # Global styles, the shared classes and the CSS variables (colors, shadows, corners)
├── docs/                                 # Project documentation
├── docker-compose.yml                    # Starts the PostgreSQL 17 database and Mailpit (local emails)
└── README.md                             # Project overview
```

---

## 6. Infrastructure & Quality Pipeline

### Frontend Styling
- Every color, shadow and corner radius is a CSS variable in `frontend/src/styles.css`, named by its role (`--color-primary`, `--color-text-muted`, `--color-error`, `--radius-control`...). Components use them with `var(--name)`, never hex codes (ADR 012 in `decisions.md`).
- The pieces every page has are styled once, in `styles.css`: the page title (`.page-heading` and `h1`), the buttons (`.button`, `.button-secondary`, `.button-danger`), the form fields (`input`, `select`, `textarea`, `.field-error`, `.field-hint`), the messages (`.status-message`, `.empty-state`, `.error-message`, `.success-message`), `.panel`, `.back-link` and `.photo-label`. A page only sets their spacing.
- Dates are shown with `DATE_FORMAT` (`shared/date-format.ts`) inside a `<time datetime>`, and types and species with `TYPE_LABELS` and `SPECIES_LABELS`.
- There are three breakpoints, `960px`, `600px` and `420px`. Below 600px wide the layout switches to one column (filters in two columns). The header takes two rows below 960px (the brand and the account menu on top, the links below) and shortens "Post announcement" to "Post" below 600px. "About" is only in the footer.

### Configuration & Phone Access
- Values that differ between machines come from `.env` (ADR 013): the database settings, `JWT_SECRET`, `CORS_ALLOWED_ORIGINS`, `FRONTEND_URL` (the address in the poster QR code and in the boost email link), and `MAIL_HOST` / `MAIL_PORT` (the SMTP server, Mailpit by default).
- The frontend calls the backend on port 8080 of the host it was opened from, so the app also works from a phone on the same Wi-Fi when opened at the laptop's IP.

### Error Handling
- Every error answer has the same JSON body (`ErrorResponse`): the status, its name, a message, the field errors (empty when the error is not about one field) and the time. `GlobalExceptionHandler` builds it for validation errors, unreadable bodies, wrong types and every `ApiException`; anything unexpected becomes a `500` without internal details. The `401` for a missing or invalid token is written by `SecurityConfig` with the same body.
- Services throw one of the `ApiException` subclasses (`NotFoundException`, `ForbiddenException`, `BadRequestException`, `InvalidRequestException` with field errors, `PaymentException`...), each with its HTTP status, never `ResponseStatusException`.
- The rules used by several requests are written once in `validation/` (`PasswordRules`, `DisplayNameRules`, `EmailRules`, `CoordinateRules`), so the same value is accepted or refused everywhere. The frontend uses the same rules in `shared/account-rules.ts` and shows the backend's field errors under their fields (`showFieldErrors`).

### Demo Payments & Emails
- **Payments:** `DemoPaymentService` charges one of the demo cards of `V10` (`demo_card` table): it checks the card details, the expiry and the balance, then lowers the balance. It is used by `BoostService` (9.99 lei) and `TagOrderService` (card orders). `BoostService` refuses a second boost while one is running (`400 This announcement is already boosted`), before the card is checked. Only the last 4 digits are saved, in `payment`. Nothing is paid for real (see `business-model.md`).
- **Emails:** `EmailService` sends the optional confirmation emails of boosts and tag orders over SMTP (`MAIL_HOST`, `MAIL_PORT`), in a shared HTML layout. Inside a transaction it waits until the transaction commits, so a failed payment never sends an email. A failure to send is only logged, never returned to the user. Locally the emails go to Mailpit (`http://localhost:8025`).

### Cross-Origin Resource Sharing (CORS)
- Handled by `CorsConfig` allowing origins configured via `CORS_ALLOWED_ORIGINS` (defaulting to `http://localhost:4200`).
- Supports methods `GET, POST, PUT, PATCH, DELETE, OPTIONS`, allows all headers, and exposes the `Location` header so clients can retrieve newly created resource URLs.

### Interactive API Documentation
- Powered by `springdoc-openapi-starter-webmvc-ui` (v3.1.1).
- Interactive Swagger UI: `http://localhost:8080/swagger-ui.html` (public). `OpenApiConfig` adds an **Authorize** button: paste the token from `POST /auth/login` to call the endpoints that need one.
- OpenAPI Specification: `http://localhost:8080/v3/api-docs`

### CI/CD Automation (GitHub Actions)
Continuous integration is configured under `.github/workflows/ci.yml` and triggers on pushes and PRs to `main`:
1. **Backend Verification:** Uses Temurin JDK 21, executes `./mvnw verify` with Testcontainers starting a real PostgreSQL container, and checks that JaCoCo instruction coverage is >= 70%.
2. **Frontend Verification:** Uses Node 22, installs dependencies via `npm ci`, runs tests with Vitest (`npm run test:coverage`), checks statement/branch/function/line coverage >= 70%, and performs a production build (`npm run build`).
3. **Secret Scan:** Scans commit diffs with Gitleaks (v8.21.2) to prevent accidental credential commits.
4. **Migration Guard:** Validates that Flyway migrations on `main` are immutable, version numbers are unique, and new migrations contain no destructive DDL unless explicitly marked `[destructive]` in the PR title.

---

## 7. Authentication & Authorization
User accounts with JWT login (ADR 014 in `decisions.md`; endpoints and errors in `api.md`).

### How it works today
- **Accounts:** `POST /auth/register` creates a user in the `users` table (`V6`). The email is trimmed and saved in lowercase; the password is stored only as a BCrypt hash (`PasswordConfig`). Three demo accounts are seeded by `V6` (see the root `README.md`).
- **Login:** `POST /auth/login` checks the password and returns a JWT from `JwtService`: HS256, signed with `JWT_SECRET` (`.env`, at least 32 characters, otherwise the backend does not start), with the user id as subject, valid for 24 hours. The server keeps no session (`SessionCreationPolicy.STATELESS`), so restarting the backend does not log anyone out, and a token cannot be revoked before it expires.
- **Requests:** `JwtAuthenticationFilter` reads `Authorization: Bearer <token>`. A valid token makes the user id the authenticated principal; an invalid or expired token is ignored, so public endpoints still work. Services get the logged-in user from `CurrentUserService` only, never from the request.
- **Rules (`SecurityConfig`):** public are `POST /auth/register` and `/auth/login`, and `GET` on announcements, photos, posters, an announcement's sightings and `/stats` (also Swagger UI and `/v3/api-docs`). Everything else needs a valid token, otherwise `401 Authentication is required`: `GET /auth/me`, creating and changing announcements and photos, boosts, messages and conversations, adding and deleting sightings, notifications, the profile and tag orders. CSRF is disabled (no cookies are used) and CORS uses `CorsConfig`.
- **Frontend:** `AuthService` keeps the token, its expiry and the user in the browser's local storage, and logs the user out when the token expires. `authInterceptor` adds the `Authorization` header to every backend request; when the backend answers `401` to a request that had a token, the user is sent to `/login` with the page they were on as `returnUrl`. The header shows **Messages** (with the unread count), the notification bell, **Post announcement** and the display name only when logged in; the display name opens a menu with **Profile** and **Log out**, which closes on a click outside it, on Esc and on navigation. Route guards (`auth.guards.ts`): `loggedInGuard` sends a guest who opens `/announcements/new`, `/announcements/:id/edit`, `/announcements/:id/boost`, `/messages`, a conversation, `/notifications`, `/notifications/settings`, `/profile` or `/tag/checkout` to `/login` with that page as `returnUrl`; `guestGuard` sends a logged-in user who opens `/login` or `/register` to `/announcements`.
- **Owner check:** `CurrentUserService.requireOwner()` lets only the owner edit an announcement, change its status, add photos or boost it; another user gets `403 Forbidden` (`You can only change your own announcements`). Checks run in the order `401`, `400`, `404`, `403`. `POST /announcements` saves the logged-in user as the owner, and `V8` makes `owner_id` required.
- **`ownerId`** is in the responses of `GET /announcements/{id}`, `POST`, `PUT` and `PATCH` (not in the list), so the details page shows **Boost** (or `Boosted until <date>` while a boost is running), **Edit** and **Mark as resolved** / **Mark as active** only to the owner, and **Send a message** to everyone else. The edit page checks it too, and shows `You can only change your own announcements.` to anyone else.
- **Messages and sightings:** `MessageService` lets a non-owner write only to the owner, and the owner answer only someone who wrote; only the two people in a conversation can read it. `SightingService` lets the reporter or the announcement owner delete a sighting. Both answer `403` otherwise (the exact errors are in `api.md`, sections 3.5 and 3.7).
- The reporter's contact details (`contact_name`, `contact_phone`) are still stored on the announcement and returned by `GET /announcements/{id}`. Since `V9` the phone is optional, so the owner can be reached only through messages.

### Notifications
- The bell (`notification-bell`) asks for the unread count when the header loads and every 30 seconds (ADR 015), and changes it right away when notifications are read. `/notifications/settings` saves the area chosen on the map (ADR 015, `api.md` section 3.6).