# Backend

This folder contains the backend of SafePaws, built with Java.

It handles the application logic, the API used by the frontend, the printable PDF posters with a QR code, and the connection to the PostgreSQL database.

## Prerequisites
* **Java 21**
* **Docker & Docker Compose** (for the PostgreSQL database)

## How to Run

### 1. Environment Variables
Copy the `.env.example` template to a new `.env` file in the **root** of the repository:
```bash
cp ../.env.example ../.env
```
Ensure the database variables (`DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`) match your local setup. The backend reads `.env` from `backend/` or from the repository root.

**`JWT_SECRET` (required):** the secret that signs the login tokens (HS256). `.env.example` contains a placeholder, so a fresh `cp .env.example .env` starts. If you created your `.env` before the login was added, add the line yourself, otherwise the backend does not start (the placeholder `${JWT_SECRET}` cannot be resolved):
```bash
JWT_SECRET=change-me-to-a-random-256-bit-secret-at-least-32-chars
```
For your own machine, replace it with a random value of at least 32 characters, for example the output of `openssl rand -base64 48`. A shorter value stops the backend at startup with `JWT_SECRET must be at least 32 characters`. Never commit a real secret: it only goes in `.env`. Changing it logs everyone out, because existing tokens no longer verify.

Optional variables (the defaults are in `src/main/resources/application.properties`):

| Variable | Default | What it is for | Example |
|---|---|---|---|
| `CORS_ALLOWED_ORIGINS` | `http://localhost:4200` | The frontend addresses allowed to call the API from a browser, comma-separated. | `http://localhost:4200,http://192.168.1.23:4200` |
| `FRONTEND_URL` | `http://localhost:4200` | The frontend address in the QR code printed on the poster and in the "View your announcement" link of the boost email (`FRONTEND_URL/announcements/{id}`). | `http://192.168.1.23:4200` |
| `MAIL_HOST` | `localhost` | The SMTP server that receives the confirmation emails (boost, tag order). | `localhost` |
| `MAIL_PORT` | `1025` | Its SMTP port. `docker-compose.yml` also uses it as the host port of Mailpit. | `1025` |

To open the app from a phone on the same Wi-Fi, put the laptop IP in both, for example `FRONTEND_URL=http://192.168.1.23:4200` and `CORS_ALLOWED_ORIGINS=http://localhost:4200,http://192.168.1.23:4200`, then restart the backend. The IP only goes in `.env`, never in `.env.example`. The full steps are in `docs/usage-guide.md`.

### 2. Start the Database and Mailpit
From the repository root, start the containers:
```bash
docker compose up -d
```
This starts PostgreSQL and **Mailpit** (`axllent/mailpit`, container `safepaws-mailpit`), a local mail server for development:

- **SMTP on port 1025** (`MAIL_PORT`): the backend sends the confirmation emails of boosts and tag orders here, so they never leave your computer.
- **Web UI on `http://localhost:8025`**: open it to read the emails.

An email is sent only when the user fills in the optional email, and only after the payment or the order is saved. If Mailpit is not running, sending fails quietly (it is only logged): the boost or the order still works.

### 3. Run the Spring Boot Server
Navigate to the `backend/` directory and start the application using the Maven wrapper:
```bash
# Windows
.\mvnw.cmd spring-boot:run

# Mac/Linux
./mvnw spring-boot:run
```
Flyway will automatically run the migrations on startup (SQL in `src/main/resources/db/migration`, Java in `src/main/java/db/migration`) and seed the test announcements and demo photos. The API runs on `http://localhost:8080`, with the interactive documentation at `http://localhost:8080/swagger-ui.html` (public, no login needed).

To start again from the demo data (and get recent demo dates before a demo), run `docker compose down -v`, then `docker compose up -d` and start the backend again.

## API

| Method | Endpoint | What it does |
|---|---|---|
| `POST` | `/auth/register` | Creates an account (public) |
| `POST` | `/auth/login` | Logs in and returns a JWT valid for 24 hours (public) |
| `GET` | `/auth/me` | The logged-in user (token) |
| `POST` | `/announcements` | Creates an announcement (token) |
| `GET` | `/announcements` | Lists announcements, with optional filters, distance and sorting |
| `GET` | `/announcements/{id}` | One announcement with all its details |
| `PUT` | `/announcements/{id}` | Edits an announcement (token) |
| `PATCH` | `/announcements/{id}/status` | Marks an announcement as `RESOLVED` or `ACTIVE` (token) |
| `POST` | `/announcements/{id}/photos` | Uploads photos, JPG or PNG, max 5 MB each and 5 per announcement (token) |
| `GET` | `/photos/{id}` | One photo |
| `GET` | `/announcements/{id}/poster` | The printable A4 PDF poster, with a QR code to the announcement |
| `POST` | `/announcements/{id}/boost` | Boosts an active announcement for 7 days, 9.99 lei with a demo card; not again while a boost is running (token, owner only) |
| `POST` | `/announcements/{id}/messages` | Sends a message about an announcement (token) |
| `GET` | `/announcements/{id}/messages?with={userId}` | One conversation, oldest first; marks it as read (token) |
| `GET` | `/conversations` | All my conversations, newest first (token) |
| `GET` | `/messages/unread-count` | How many messages I have not read (token) |
| `POST` | `/announcements/{id}/sightings` | Adds a sighting to an active lost pet (token) |
| `GET` | `/announcements/{id}/sightings` | The sightings of an announcement, in the order the pet was seen |
| `DELETE` | `/sightings/{id}` | Deletes a sighting; its reporter or the announcement owner (token) |
| `GET` / `PUT` / `DELETE` | `/notifications/area` | My notification area: a point and a radius of 1 to 20 km (token) |
| `GET` | `/notifications` | My last 50 notifications, newest first (token) |
| `GET` | `/notifications/unread-count` | How many notifications I have not read (token) |
| `PATCH` | `/notifications/{id}/read`, `/notifications/read-all` | Marks one or all notifications as read (token) |
| `PUT` | `/users/me` | Changes my display name (token) |
| `PUT` | `/users/me/password` | Changes my password (token) |
| `GET` | `/users/me/announcements` | All my announcements, active and resolved (token) |
| `POST` | `/tag-orders` | Orders SafePaws Tags, by demo card or cash on delivery (token) |
| `GET` | `/stats` | Public statistics for the About page |

"(token)" means the request needs `Authorization: Bearer <token>`, from `POST /auth/login`; without it the answer is `401`. Everything else is public. Only the owner may edit an announcement, change its status, add photos or boost it; another user gets `403`. Every error has the same JSON body (status, error, message, field errors and time).

The requests, responses and error messages are in `docs/api.md`. Ready-made requests with the demo accounts are in [`auth.http`](auth.http) (IntelliJ HTTP Client).

## Project structure

```
src/main/java/com/ninelives/safepaws/
├── controller/   REST endpoints
├── service/      business logic, the PDF poster (OpenPDF), the QR code (ZXing), the demo payments and the emails
├── repository/   database access and the list filters
├── model/        JPA entities and enums
├── dto/          request and response records
├── exception/    error handling: one ApiException hierarchy and one JSON format for every error
├── validation/   the rules shared by several requests (password, display name, email, coordinates)
│                 and custom checks (password length in UTF-8 bytes, whole numbers, Romanian counties)
└── config/       CORS, Spring Security and the JWT filter, BCrypt password encoder, Swagger "Authorize" button
src/main/java/db/migration/
└── V4            Java migration that loads the demo photos
src/main/resources/
├── application.properties
├── db/migration/     SQL migrations (V1, V2, V3, V5 to V11)
├── db/demo-photos/   demo images loaded by V4
└── fonts/            DejaVu Sans and DejaVu Sans Bold, for the Romanian letters on the poster
```

The next migration is `V12`. Merged migrations are never edited; a fix goes in a new migration. SQL and Java migrations share version numbers, so check both folders before choosing one.

## Testing & Code Coverage
The repository and migration tests run against a real PostgreSQL instance started by Testcontainers, so Docker must be running. To run the test suite and verify the 70% JaCoCo coverage threshold:
```bash
# Windows
.\mvnw.cmd clean verify

# Mac/Linux
./mvnw clean verify
```

The test helpers shared by all tests are in `src/test/java/com/ninelives/safepaws/support/`: `TestEntities` builds users and entities with an id, and `SecurityTestSupport` logs a user in (`logInAs(id)`, `logOut()`).

If the repository and migration tests fail with `Failed to load ApplicationContext`, Docker Desktop is not running. The coverage report is in `target/site/jacoco/index.html`.