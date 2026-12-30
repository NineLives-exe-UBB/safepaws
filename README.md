# SafePaws 🐾

Developed by **NineLives.exe** for the Collective Project course at Babeș-Bolyai University.

SafePaws is a collaborative web platform designed to help communities report, track, and reunite lost and found pets.

---

## ✨ Features

- **Browse announcements:** lost and found pets as cards, with filters (type, species, status, color, breed, area) and distance from you ("Closest first", radius).
- **Map:** every announcement as a pin, red for lost and green for found.
- **Post an announcement:** details, up to 5 photos and the place picked on the map.
- **Announcement page:** photo gallery, details, the contact with a tap-to-call number (the phone is optional), the location on the map, and "Mark as resolved" when the pet is back home.
- **Edit an announcement:** the owner can change the details and the location and add more photos.
- **Messages:** write to the owner of an announcement without a public phone number; a Messages page with all your conversations and an unread count in the header, refreshed every 30 seconds.
- **Sightings:** "I saw it here" on the map of a lost pet; the sightings form a trail in the order the pet was seen.
- **Printable poster:** a one-page PDF with the photo, the details and a QR code that opens the announcement online.
- **Accounts:** register and log in; reading is public, while posting, editing, messages and sightings need an account, and only the owner can change an announcement.
- **Notifications:** choose an area on the map and get a notification for every new announcement inside it, shown by a bell in the header with the unread count, refreshed every 30 seconds, and a Notifications page with all of them.
- **Rewards:** the owner of a lost pet can offer a reward (1 to 10000 lei), shown as a badge on the card, the map popup and the announcement page.
- **Boost:** the owner can pay 9.99 lei (demo card) to show an active announcement first in the list for 7 days (see below).
- **Share:** share an active announcement through the phone's share menu, or WhatsApp, Facebook and "Copy link".
- **Profile:** change your display name and password, and see all your announcements.
- **SafePaws Tag:** order a collar tag with your pet's name and a QR code, paid by demo card or cash on delivery (from 29 lei). Scanning the tag is planned.
- **Confirmation emails:** an optional email after a boost or a tag order, caught locally by Mailpit (`http://localhost:8025`).
- **About and Support pages:** what SafePaws is, live numbers (`GET /stats`), and a demo donation form (no money is taken). Partner banners (fictional) on wide screens.
- **Works on phones:** the pages adapt to small screens, and the app can be opened from a phone on the same Wi-Fi.

---

## 💳 Announcement Boosts

Announcement owners can pay **9.99 lei** to boost an active announcement using the demo payment system.

- **7-day visibility:** boosted announcements appear before regular announcements for 7 days.
- **Active only:** a boost counts only while the announcement is active; a resolved announcement is not shown first, even before its boost ends.
- **Existing sorting preserved:** `newest`, `oldest`, and `closest` still apply within boosted and regular groups.
- **One at a time:** while a boost is running, another one cannot be bought (`400 This announcement is already boosted`); once it has ended, a new boost lasts 7 days from the new payment.
- **Demo cards:** the 4 test cards of `V10` (works, insufficient funds, always declined, expired) are listed in the [Usage & Setup Guide](./docs/usage-guide.md#boosting-an-announcement-announcementsidboost).
- **Secure demo payments:** card details are validated, and payment history stores only the last four card digits.
- **Atomic transactions:** the card deduction, payment record, and boost update are committed or rolled back together.
- **Optional confirmation:** a payment confirmation email can be requested during checkout.
- **Owner-only:** only the announcement owner can boost an `ACTIVE` announcement.

**API:** `POST /announcements/{id}/boost`

See [API Specification](./docs/api.md) for request fields, responses, and error codes, and the [Business Model](./docs/business-model.md) for how boosts, the SafePaws Tag, partner banners and donations fit together.

---

## 🛠️ Tech Stack

- **Backend:** Java 21, Spring Boot 4.1 (Spring Web, Spring Data JPA, Bean Validation, Spring Security with JWT login, Spring Mail), SpringDoc OpenAPI (Swagger UI), OpenPDF (posters), ZXing (QR codes)
- **Frontend:** Angular 22, TypeScript, HTML, CSS, Leaflet with OpenStreetMap tiles (maps)
- **Database & Migrations:** PostgreSQL 17, Flyway
- **Docker:** Docker Compose runs the local PostgreSQL database and Mailpit (catches the confirmation emails, web UI at `http://localhost:8025`); Testcontainers starts a PostgreSQL container for the backend tests
- **Testing & Quality:** JUnit 5, Mockito, Testcontainers, JaCoCo (backend); Vitest with jsdom (frontend). Both fail under 70% coverage. GitHub Actions runs the tests on every pull request.
- **Tooling:** IntelliJ IDEA (Backend), VS Code (Frontend), Prettier (frontend formatting), Git, Trello

---

## 🚀 How to Run

1. **Database:**
   ```bash
   cp .env.example .env
   docker compose up -d
   ```
   *(See [Database Guide](docs/database.md) for connection settings and troubleshooting port conflicts).*

2. **Backend:**
   ```bash
   cd backend
   ./mvnw spring-boot:run
   ```
   *(Flyway runs automatically to create tables and load seed data).*

3. **Frontend:**
   ```bash
   cd frontend
   npm install
   npm start
   ```
   *(Access the app at `http://localhost:4200`). For full setup details, opening the app from a phone, and resetting the data before a demo, see the [Usage & Setup Guide](docs/usage-guide.md).*

---

## 🔑 Demo accounts

Flyway seeds three demo accounts (`V6__users_and_owners.sql`). They exist only in your local database and are for demos and testing; never use this password for a real account.

| Email | Display name | Password |
|---|---|---|
| `ana@safepaws.dev` | Ana Pop | `SafePaws1!` |
| `mihai@safepaws.dev` | Mihai Rus | `SafePaws1!` |
| `elena@safepaws.dev` | Elena Moldovan | `SafePaws1!` |

The 22 demo announcements are shared between the three accounts (V6 sets `owner_id`); announcement 1 (Mitzi) belongs to Ana. Since `V11` the owner is also the contact of each demo announcement, with one phone per account (`0700000101`, `0700000102`, `0700000103`). Mitzi also has 4 demo sightings and 2 demo conversations, Ana with Mihai and Ana with Elena (`V9`). Log in at `http://localhost:4200/login`, or use the ready-made requests in [`backend/auth.http`](backend/auth.http) (accounts, announcements, messages, sightings, notifications, statistics, rewards, the profile, boosts and tag orders, including the error cases). A `docker compose down -v` recreates the accounts and removes any account registered by hand.

---

## 📚 Project Documentation

All design records, specifications, and project management files are organized in the [`docs/`](./docs) directory:

- [Team Workflow & Guidelines](./docs/workflow.md) — Git branching, PR rules, commit conventions, and clean code standards.
- [Architecture Decisions (ADRs)](./docs/decisions.md) — Tech stack choices, testing thresholds, photo storage, search, maps, user accounts with JWT, posters, styling, configuration, and how messages and notifications reach the user.
- [System Architecture](./docs/architecture.md) — High-level architecture, data flows, module organization, and the CI pipeline.
- [Database Design](./docs/database.md) — Tables, relationships, indexes, and Flyway migrations.
- [API Specification](./docs/api.md) — REST endpoints, request/response models, and standard error formats.
- [Testing & QA](./docs/testing.md) — Automated tests, coverage thresholds (70%+), manual test scenarios, and bug reporting.
- [Usage & Setup Guide](./docs/usage-guide.md) — Using the app, local environment setup, and running the tests.
- [Business Model](./docs/business-model.md) — What stays free, boosts, the SafePaws Tag, partner banners and donations, and what is implemented or planned.
- [Test Plan](./docs/test-plan.md) — The test plan for rewards, boosts, tags and the public pages.
- [Team Decisions](./docs/decisions/) — Each member's decisions and messages for the team.

---

## 👥 The Team (NineLives.exe)

| Name | Role |
|---|---|
| **Vanessza** | Team Lead |
| **Antonia** | Backend |
| **Patrick** | Backend |
| **Alexandru** | Backend |
| **Victor** | Frontend |
| **Luca** | Frontend |
| **Matei** | Databases |
| **Jessica** | Testing |
| **Tudor** | Documentation |