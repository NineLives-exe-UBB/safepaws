# Database Design & Schema

## 1. Overview & Technology Stack
SafePaws uses **PostgreSQL 17**, containerized via Docker Compose. Schema migrations and seed data are managed automatically on backend startup using **Flyway**. SQL migrations are in `backend/src/main/resources/db/migration`, and Java migrations are in `backend/src/main/java/db/migration`. Both share one version sequence.

### Migration Ledger
| Migration | Description |
|---|---|
| `V1__create_tables.sql` | Initializes the core `announcement` and `photo` tables with strict constraints, indexes, and foreign keys. |
| `V2__test_data.sql` | Seeds 14 fictional test announcements in and around Cluj-Napoca, with 2 photos (Mitzi, photo id 1, and Rex, photo id 2). |
| `V3__search_support.sql` | Enables the `unaccent` extension (diacritic-insensitive search), adds indexes on `type`, `species` and `status`, gives every V2 announcement coordinates, changes every area to the "Neighborhood, City" format, and adds 8 announcements in other cities (22 in total). |
| `V4__Seed_demo_photos.java` | Java migration that loads 23 demo photos from `backend/src/main/resources/db/demo-photos/` (CC0 images from Wikimedia Commons, sources in `SOURCES.md` there), so every announcement has a main photo (25 photos in total). |
| `V5__complete_demo_data.sql` | Completes the demo announcements (breed, color, distinctive marks) so each description matches its photo. |
| `V6__users_and_owners.sql` | Adds the `users` table and `announcement.owner_id` (ADR 014), creates the 3 demo accounts and shares the 22 demo announcements between them. |
| `V7__messages_and_sightings.sql` | Adds the `message` table (messages about an announcement between two users) and the `sighting` table ("I saw it here" points for the map trail). |
| `V8__require_announcement_owner.sql` | Makes `announcement.owner_id` required. Announcements without an owner (only possible on a local database, from before the backend set it) are given to Ana first. |
| `V9__notifications_and_optional_phone.sql` | Adds the `notification` table and a notification area on `users` (a point and a radius in km), makes `announcement.contact_phone` optional, and adds demo messages and sightings for Mitzi (announcement 1). |
| `V10__payments_tags_and_rewards.sql` | Adds `announcement.reward` and `announcement.boosted_until`, the `demo_card`, `tag_order` and `payment` tables, the 4 test cards, a reward on every LOST demo announcement, and marks Rocky (announcement 17) as resolved. |
| `V11__demo_contacts_match_owners.sql` | Makes every demo account the contact of its own demo announcements: the contact name becomes the owner's display name, and the placeholder phones are replaced by one phone per account. |

Until V11, test announcements are matched across migrations by their fictional placeholder phone numbers (`0700000001`–`0700000022`), not by ID. V11 replaces those phones, so a later migration cannot find them by phone any more. The dates of the V3 announcements are relative to when the migration runs, so they are always recent.

On a fresh database: 22 announcements (12 LOST, 10 FOUND; 17 ACTIVE, 5 RESOLVED; 10 without a pet name; all with coordinates), 25 photos and 3 users. Announcements 9, 13 and 21 have 2 photos each. Every demo announcement has a phone; to test one without a phone, create it through the API. No account has a notification area, and there are no notifications, boosts, tag orders or payments.

### Demo messages and sightings (V9)
Mitzi (announcement 1, Ana's lost kitten) has the demo data. The times are relative to when Mitzi was lost (`event_date`): all of them are after it and at most 4 days later, so they are never in the future.

- **Sightings:** a trail of 4 around Mănăștur, 3 from Mihai and 1 from Elena, from the morning after she was lost to 4 days later.
- **Messages:** 2 conversations about Mitzi. Ana and Mihai: 4 messages, the last one from Mihai is unread. Ana and Elena: 2 messages, Ana's answer is unread. So Ana and Elena each have 1 unread message, and Mihai has none.

### Demo cards and rewards (V10)
The 4 test cards for the boost and the SafePaws Tag checkout. All have the holder name `SafePaws Demo` and the CVC `123`; the payment service does not check the holder name.

| Card number | Expiry | Balance (lei) | What happens |
|---|---|---|---|
| `4242 4242 4242 4242` | 12/2030 | 1000 | Paid |
| `4000 0000 0000 0002` | 12/2030 | 1000 | Always declined (`always_declined`) |
| `4000 0000 0000 9995` | 12/2030 | 5 | Insufficient funds |
| `4000 0000 0000 0069` | 12/2025 | 1000 | Expired |

A payment lowers the card's balance, so after many tests the valid card can run out; resetting the database restores it.

Every LOST announcement has a reward: Mitzi 200, Rex 300, Kiwi 100, Luna 150, Bobi 250, Bunny 100, Tom 150, Max 500, Pufi 200, Rocky 400, Coco 300, Mia 150 lei. The FOUND ones have none. Rocky (17, Mihai's) is resolved in `V10`, so the About page shows 5 pets reunited.

### Demo accounts (V6)
All three use the password `SafePaws1!`. It is stored only as a BCrypt hash; the password itself is public, for the demo.

| Email | Display name | Contact phone (V11) | Owns announcements | Resolved | With 2 photos |
|---|---|---|---|---|---|
| `ana@safepaws.dev` | Ana Pop | `0700000101` | 1, 4, 7, 10, 13, 16, 19, 22 | 10 | 13 |
| `mihai@safepaws.dev` | Mihai Rus | `0700000102` | 2, 8, 9, 11, 12, 17, 20 | 12, 17 | 9 |
| `elena@safepaws.dev` | Elena Moldovan | `0700000103` | 3, 5, 6, 14, 15, 18, 21 | 6, 21 | 21 |

The numbers are the ids on a fresh database (until V11 they were also the last digits of the placeholder phone). Since V11, the contact of every demo announcement is its owner: the display name and the phone in the table, so the details page and My announcements show the logged-in user as the contact. Every account owns LOST and FOUND, active and resolved announcements, so each one can be used to test the owner rules.

---

## 2. Entity-Relationship Model

Below is the conceptual and physical ER diagram:

![Database Schema](db_stuff/SafePaws.drawio.png)

### Relationships
- **Announcement to Photos (`1 : N`):** An announcement can have zero to 5 photos (the limit is checked by the backend); each photo belongs to exactly one announcement.
- **User to Announcements (`1 : N`):** A user owns zero or more announcements; each announcement has exactly one owner (`announcement.owner_id`, required since `V8`).
- **Announcement to Messages (`1 : N`):** Every message is about one announcement and goes from one user (`sender_id`) to another (`recipient_id`). A conversation is all the messages about one announcement between the same two users.
- **Announcement to Sightings (`1 : N`):** Every sighting belongs to one announcement and was reported by one user (`reporter_id`).
- **User to Notifications (`1 : N`):** Every notification tells one user (`user_id`) about one new announcement (`announcement_id`) inside their notification area. A user gets at most one notification per announcement.
- **User to Tag Orders (`1 : N`):** Every SafePaws Tag order was placed by one user (`tag_order.user_id`).
- **Payments (`N : 1`):** Every payment was made by one user (`user_id`), either for a boost (`announcement_id`) or for a tag order (`tag_order_id`), never both. A cash on delivery order has no payment.
- **Cascade Deletion:** `ON DELETE CASCADE` is enforced on `photo.announcement_id`, `message.announcement_id`, `sighting.announcement_id` and `notification.announcement_id`. Deleting an announcement automatically deletes its photos, messages, sightings and notifications. Payments are kept: deleting a boosted announcement only empties `payment.announcement_id` (`ON DELETE SET NULL`). Users are never deleted in cascade: a user who still owns announcements, messages, sightings, notifications, tag orders or payments cannot be deleted.

---

## 3. Table Definitions

### Table: `announcement`
Stores lost and found pet reports.

| Column | Type | Required | Constraints / Default | Description |
|---|---|---|---|---|
| `id` | `BIGINT` | Yes | `GENERATED ALWAYS AS IDENTITY PRIMARY KEY` | Unique identifier. |
| `type` | `VARCHAR(10)` | Yes | `CHECK (type IN ('LOST', 'FOUND'))` | Announcement category. |
| `species` | `VARCHAR(20)` | Yes | `CHECK (species IN ('CAT', 'DOG', 'OTHER'))` | Animal species. |
| `pet_name` | `VARCHAR(50)` | No | — | Name of the pet (if known). |
| `breed` | `VARCHAR(100)` | No | — | Pet breed. |
| `color` | `VARCHAR(100)` | No | — | Distinctive pet coloration. |
| `distinctive_marks` | `VARCHAR(500)` | No | — | Scars, collar details, markings. |
| `event_date` | `TIMESTAMP` | Yes | — | Date/time the pet was lost or found. |
| `latitude` | `DOUBLE PRECISION`| No | Range: `[-90, 90]` | Coordinate latitude (set together with longitude). |
| `longitude` | `DOUBLE PRECISION`| No | Range: `[-180, 180]` | Coordinate longitude (set together with latitude). |
| `area` | `VARCHAR(150)` | Yes | — | "Neighborhood, City" (e.g., "Mănăștur, Cluj-Napoca"). |
| `contact_name` | `VARCHAR(100)` | Yes | — | Name of contact person. |
| `contact_phone` | `VARCHAR(20)` | No | Stored as text | Phone number (preserves leading `0` / `+40`). Optional since V9: without it, the owner can be reached only through messages. |
| `status` | `VARCHAR(10)` | Yes | `CHECK (status IN ('ACTIVE', 'RESOLVED'))`, Default: `'ACTIVE'` | Current status of the report. Changed with `PATCH /announcements/{id}/status` ("Mark as resolved" / "Mark as active" on the details page). |
| `created_at` | `TIMESTAMP` | Yes | Default: `CURRENT_TIMESTAMP` | Record creation timestamp. |
| `owner_id` | `BIGINT` | Yes | `FOREIGN KEY` references `users(id)` | The user who posted the announcement (`ownerId` in the API), set by the backend from the logged-in user. Added in V6, required since V8. |
| `reward` | `NUMERIC(10,2)` | No | `CHECK (reward > 0)` | Reward in lei (`reward` in the API). The backend allows it only on LOST announcements, as a whole number from 1 to 10000. Added in V10. |
| `boosted_until` | `TIMESTAMP` | No | — | End of a paid boost (`boostedUntil`). The announcement comes first in the list while this is in the future and its status is `ACTIVE` (`Announcement.isBoostedAt`). Added in V10. |

---

### Table: `users`
Stores user accounts (ADR 014). The name is plural because `user` is a reserved word in PostgreSQL.

| Column | Type | Required | Constraints / Default | Description |
|---|---|---|---|---|
| `id` | `BIGINT` | Yes | `GENERATED ALWAYS AS IDENTITY PRIMARY KEY` | Unique identifier, kept in the JWT. |
| `email` | `VARCHAR(255)` | Yes | `UNIQUE`, `CHECK (email = lower(btrim(email)))` | Login email, saved trimmed and in lowercase by the backend. |
| `password_hash` | `VARCHAR(60)` | Yes | — | BCrypt hash (`$2a$10$...`, 60 characters). The password itself is never stored or returned. |
| `display_name` | `VARCHAR(50)` | Yes | Not blank | Name shown in the app. The backend also requires 2 to 50 characters after trimming (`DisplayNameRules`), at register and on the profile. |
| `created_at` | `TIMESTAMP` | Yes | Default: `CURRENT_TIMESTAMP` | Registration timestamp. |
| `notify_latitude` | `DOUBLE PRECISION` | No | Range: `[-90, 90]` | Center of the notification area (`latitude` in `/notifications/area`). Added in V9. |
| `notify_longitude` | `DOUBLE PRECISION` | No | Range: `[-180, 180]` | Center of the notification area (`longitude`). Added in V9. |
| `notify_radius_km` | `INTEGER` | No | Range: `[1, 20]` | Radius of the notification area in km (`radiusKm`). Added in V9. |

The three `notify_` columns are either all set or all empty (`ck_users_notify_area_complete`). Empty means the user has not chosen an area and gets no notifications; `DELETE /notifications/area` sets them back to empty.

---

### Table: `demo_card`
Test cards for the demo payment service. Nothing is paid for real: a payment only lowers `balance`. Added in V10.

| Column | Type | Required | Constraints / Default | Description |
|---|---|---|---|---|
| `id` | `BIGINT` | Yes | `GENERATED ALWAYS AS IDENTITY PRIMARY KEY` | Unique identifier. |
| `card_number` | `VARCHAR(16)` | Yes | `UNIQUE`, 16 digits | Card number, without spaces. |
| `holder_name` | `VARCHAR(100)` | Yes | — | Name on the card (not checked by the payment service). |
| `exp_month` | `INTEGER` | Yes | Range: `[1, 12]` | Expiry month. |
| `exp_year` | `INTEGER` | Yes | Range: `[2000, 2099]` | Expiry year, 4 digits. |
| `cvc` | `VARCHAR(3)` | Yes | 3 digits | Stored in plain text, because these cards are public test data. |
| `balance` | `NUMERIC(10,2)` | Yes | `CHECK (balance >= 0)` | Money left on the card, in lei. |
| `always_declined` | `BOOLEAN` | Yes | Default: `false` | The bank always refuses this card (`402` "The card was declined"). |

---

### Table: `tag_order`
A SafePaws Tag order. The prices are calculated by the backend and saved as they were when ordering. Added in V10.

| Column | Type | Required | Constraints / Default | Description |
|---|---|---|---|---|
| `id` | `BIGINT` | Yes | `GENERATED ALWAYS AS IDENTITY PRIMARY KEY` | Unique identifier. |
| `order_number` | `VARCHAR(20)` | Yes | `UNIQUE`, Default: `SP-<year>-<number>` | For example `SP-2026-0001`. Filled in by the database from `tag_order_number_seq` when left out of the insert. |
| `user_id` | `BIGINT` | Yes | `FOREIGN KEY` references `users(id)` | Who placed the order. |
| `pet_name` | `VARCHAR(12)` | Yes | Not blank | The name engraved on the tag. |
| `shape` | `VARCHAR(10)` | Yes | `ROUND`, `BONE`, `HEART` | Tag shape. |
| `color` | `VARCHAR(10)` | Yes | `SILVER`, `GOLD`, `PINK`, `TURQUOISE` | Tag color. |
| `quantity` | `INTEGER` | Yes | Range: `[1, 5]` | Number of tags. |
| `full_name` | `VARCHAR(100)` | Yes | — | Delivery name. |
| `email` | `VARCHAR(255)` | No | — | Only for the confirmation email. |
| `phone` | `VARCHAR(10)` | Yes | `07` + 8 digits | Romanian mobile number. |
| `address` | `VARCHAR(200)` | Yes | — | Street and number. |
| `city` | `VARCHAR(100)` | Yes | — | City. |
| `county` | `VARCHAR(50)` | Yes | — | County (checked against the list by the backend). |
| `postal_code` | `VARCHAR(6)` | Yes | 6 digits | Postal code. |
| `payment_method` | `VARCHAR(20)` | Yes | `CARD`, `CASH_ON_DELIVERY` | How the order is paid. |
| `unit_price` | `NUMERIC(10,2)` | Yes | `> 0` | Price of one tag, in lei. |
| `subtotal` | `NUMERIC(10,2)` | Yes | `= unit_price * quantity` | |
| `shipping` | `NUMERIC(10,2)` | Yes | `>= 0` | Shipping, in lei. |
| `cod_fee` | `NUMERIC(10,2)` | Yes | Default: `0`; `0` for `CARD` | Cash on delivery fee. |
| `total` | `NUMERIC(10,2)` | Yes | `= subtotal + shipping + cod_fee` | What the customer pays. |
| `status` | `VARCHAR(10)` | Yes | `CHECK (status IN ('PLACED'))`, Default: `'PLACED'` | Order status. |
| `created_at` | `TIMESTAMP` | Yes | Default: `CURRENT_TIMESTAMP` | When the order was placed. |

---

### Table: `payment`
A demo card payment, for a boost or a tag order. Added in V10.

| Column | Type | Required | Constraints / Default | Description |
|---|---|---|---|---|
| `id` | `BIGINT` | Yes | `GENERATED ALWAYS AS IDENTITY PRIMARY KEY` | Unique identifier. |
| `user_id` | `BIGINT` | Yes | `FOREIGN KEY` references `users(id)` | Who paid. |
| `announcement_id` | `BIGINT` | No | `FOREIGN KEY` references `announcement(id)` `ON DELETE SET NULL` | The boosted announcement. |
| `tag_order_id` | `BIGINT` | No | `FOREIGN KEY` references `tag_order(id)` | The paid tag order. At most one of `announcement_id` and `tag_order_id` is set. |
| `amount` | `NUMERIC(10,2)` | Yes | `CHECK (amount > 0)` | Amount in lei. |
| `card_last4` | `VARCHAR(4)` | Yes | 4 digits | Last 4 digits of the card. The full number and the CVC are never saved. |
| `created_at` | `TIMESTAMP` | Yes | Default: `CURRENT_TIMESTAMP` | When the payment was made. |

---

### Table: `notification`
A new announcement posted inside a user's notification area (ADR 015). Added in V9.

| Column | Type | Required | Constraints / Default | Description |
|---|---|---|---|---|
| `id` | `BIGINT` | Yes | `GENERATED ALWAYS AS IDENTITY PRIMARY KEY` | Unique identifier. |
| `user_id` | `BIGINT` | Yes | `FOREIGN KEY` references `users(id)`, `UNIQUE (user_id, announcement_id)` | Who is notified. |
| `announcement_id` | `BIGINT` | Yes | `FOREIGN KEY` references `announcement(id)` `ON DELETE CASCADE` | The new announcement. |
| `created_at` | `TIMESTAMP` | Yes | Default: `CURRENT_TIMESTAMP` | When the notification was created. |
| `read_at` | `TIMESTAMP` | No | — | When the user read it; empty means unread (`"read": false` in the API). |

---

### Table: `message`
Messages about an announcement between two users, so they can talk without a public phone number. Added in V7.

| Column | Type | Required | Constraints / Default | Description |
|---|---|---|---|---|
| `id` | `BIGINT` | Yes | `GENERATED ALWAYS AS IDENTITY PRIMARY KEY` | Unique identifier. |
| `announcement_id` | `BIGINT` | Yes | `FOREIGN KEY` references `announcement(id)` `ON DELETE CASCADE` | The announcement the message is about. |
| `sender_id` | `BIGINT` | Yes | `FOREIGN KEY` references `users(id)` | Who wrote it. |
| `recipient_id` | `BIGINT` | Yes | `FOREIGN KEY` references `users(id)`, different from `sender_id` | Who receives it. |
| `body` | `VARCHAR(1000)` | Yes | Not blank | The message text. |
| `created_at` | `TIMESTAMP` | Yes | Default: `CURRENT_TIMESTAMP` | When it was sent. |
| `read_at` | `TIMESTAMP` | No | — | When the recipient opened it; empty means unread. |

---

### Table: `sighting`
"I saw it here" reports, shown on the map as a trail. Added in V7.

| Column | Type | Required | Constraints / Default | Description |
|---|---|---|---|---|
| `id` | `BIGINT` | Yes | `GENERATED ALWAYS AS IDENTITY PRIMARY KEY` | Unique identifier. |
| `announcement_id` | `BIGINT` | Yes | `FOREIGN KEY` references `announcement(id)` `ON DELETE CASCADE` | The pet that was seen. |
| `reporter_id` | `BIGINT` | Yes | `FOREIGN KEY` references `users(id)` | Who reported it. |
| `latitude` | `DOUBLE PRECISION` | Yes | Range: `[-90, 90]` | Where the pet was seen. |
| `longitude` | `DOUBLE PRECISION` | Yes | Range: `[-180, 180]` | Where the pet was seen. |
| `seen_at` | `TIMESTAMP` | Yes | — | When the pet was seen (can be earlier than `created_at`). |
| `note` | `VARCHAR(500)` | No | — | Optional details ("ran towards the park"). |
| `created_at` | `TIMESTAMP` | Yes | Default: `CURRENT_TIMESTAMP` | When the sighting was reported. |

---

### Table: `photo`
Stores binary image data attached to announcements. The backend allows at most 5 photos per announcement, each up to 5 MB.

| Column | Type | Required | Constraints / Default | Description |
|---|---|---|---|---|
| `id` | `BIGINT` | Yes | `GENERATED ALWAYS AS IDENTITY PRIMARY KEY` | Unique identifier. |
| `announcement_id`| `BIGINT` | Yes | `FOREIGN KEY` references `announcement(id)` `ON DELETE CASCADE` | Associated announcement ID. |
| `data` | `BYTEA` | Yes | — | Raw binary image payload. |
| `content_type` | `VARCHAR(50)` | Yes | `CHECK (content_type IN ('image/jpeg', 'image/png'))` | MIME type of the uploaded file. |
| `file_size` | `BIGINT` | Yes | `CHECK (file_size > 0)` (in bytes) | Total image size. |
| `original_file_name` | `VARCHAR(255)`| No | — | Original upload filename. |
| `is_main` | `BOOLEAN` | Yes | Default: `false` | Primary photo flag (at most one per announcement via unique index). |
| `uploaded_at` | `TIMESTAMP` | Yes | Default: `CURRENT_TIMESTAMP` | Upload timestamp. |

### Indexes & Extensions
| Name | Definition | Added in | Purpose |
|---|---|---|---|
| `idx_announcement_created_at` | `announcement (created_at DESC)` | V1 | Index on creation time (the list is ordered by `event_date`, not by `created_at`). |
| `idx_announcement_type` | `announcement (type)` | V3 | List filter. |
| `idx_announcement_species` | `announcement (species)` | V3 | List filter. |
| `idx_announcement_status` | `announcement (status)` | V3 | List filter (the list returns only `ACTIVE` by default). |
| `idx_photo_announcement_id` | `photo (announcement_id)` | V1 | Loading the photos of announcements. |
| `uq_photo_main_per_announcement` | `UNIQUE photo (announcement_id) WHERE is_main` | V1 | At most one main photo per announcement. |
| `uq_users_email` | `UNIQUE users (email)` | V6 | One account per email; also used by login. |
| `idx_announcement_owner_id` | `announcement (owner_id)` | V6 | The announcements of a user, and the owner foreign key. |
| `idx_message_announcement_id` | `message (announcement_id, created_at)` | V7 | The messages of an announcement, in order. |
| `idx_message_sender_id` | `message (sender_id)` | V7 | Sent messages, and the sender foreign key. |
| `idx_message_recipient_id` | `message (recipient_id, created_at DESC)` | V7 | A user's inbox, newest first, and unread counts. |
| `idx_sighting_announcement_id` | `sighting (announcement_id, seen_at)` | V7 | The trail of an announcement, in the order the pet was seen. |
| `idx_sighting_reporter_id` | `sighting (reporter_id)` | V7 | The reporter foreign key. |
| `uq_notification_user_announcement` | `UNIQUE notification (user_id, announcement_id)` | V9 | At most one notification per user for each announcement. |
| `idx_notification_user_id` | `notification (user_id, created_at DESC)` | V9 | A user's notifications, newest first. |
| `idx_notification_unread` | `notification (user_id) WHERE read_at IS NULL` | V9 | The unread count, checked every 30 seconds (ADR 015). |
| `idx_notification_announcement_id` | `notification (announcement_id)` | V9 | The announcement foreign key, for deleting an announcement. |
| `uq_demo_card_number` | `UNIQUE demo_card (card_number)` | V10 | Finding a card by its number. |
| `uq_tag_order_number` | `UNIQUE tag_order (order_number)` | V10 | One order per order number. |
| `idx_tag_order_user_id` | `tag_order (user_id)` | V10 | A user's orders, and the user foreign key. |
| `idx_payment_user_id` | `payment (user_id)` | V10 | A user's payments, and the user foreign key. |
| `idx_payment_announcement_id` | `payment (announcement_id)` | V10 | The announcement foreign key, for deleting an announcement. |
| `idx_payment_tag_order_id` | `payment (tag_order_id)` | V10 | The tag order foreign key. |
| extension `unaccent` | `CREATE EXTENSION IF NOT EXISTS unaccent` | V3 | Case- and diacritic-insensitive text filters (`color`, `breed`, `area`). `unaccent` is not `IMMUTABLE`, so it is not indexed. |

---

## 4. Architectural & Schema Decisions

- **Users and owners (DEMO 2, ADR 014):** every announcement belongs to the user who posted it (`owner_id`). The contact name and phone still stay on the announcement, so they can differ from the owner's display name. In the demo data they match the owner since `V11`. The backend sets `owner_id` from the logged-in user when an announcement is posted, and `V8` makes it required, so an announcement without an owner can't be saved.
- **Optional phone (DEMO 2):** since `V9`, `contact_phone` can be empty, so the owner is reached only through messages. The demo announcements keep a phone: the placeholder phones until `V10`, because migrations found them by phone, and one phone per account since `V11`.
- **Notification area on the user:** a user has at most one area, so it is 3 columns on `users`, not a separate table. Finding the users whose area contains a new announcement is done in the backend; at this size no spatial index is needed.
- **Read state as a time:** `notification.read_at` and `message.read_at` are empty until read, so the API's `read` is `read_at IS NOT NULL`.
- **Optional phone and the CI guard:** the guard flags any line that alters a table and drops something, even `DROP NOT NULL`, which deletes no data. In `V9` the statement is split over two lines.
- **Demo passwords:** the demo accounts are created in `V6` with ready-made BCrypt hashes (cost 10, one hash per account), so no password is stored in plain text. The backend checks them with Spring's `BCryptPasswordEncoder`.
- **Money as `NUMERIC(10,2)`:** rewards, prices, balances and payments are exact decimals (`BigDecimal` in Java), never `DOUBLE PRECISION`, so 9.99 stays 9.99.
- **Demo payments (DEMO 3):** there is no real payment provider. The payment service checks the card against `demo_card` and lowers its balance; `payment` keeps only the last 4 digits. The declined card is marked with `always_declined`, so no card number is written in the Java code.
- **Order numbers from a sequence:** `tag_order.order_number` defaults to `SP-<year>-<number>` from `tag_order_number_seq`, so two orders at the same time never get the same number. Numbers are padded to 4 digits and keep growing after 9999. The year is the year the order was placed; the numbering does not restart each year.
- **Prices kept on the order:** a tag order saves its prices, so a later price change does not alter old orders. The checks only make sure the amounts add up; the price list is in the backend.
- **Reward only for LOST:** the database only checks that a reward is positive. The LOST-only and whole-number rules are in the backend, so changing an announcement's type cannot fail with a database error.
- **Boost only while active:** resolving an announcement does not empty `boosted_until`. Whether it is boosted is worked out when it is read (`ACTIVE` and `boosted_until` in the future), so a resolved announcement is not shown first, and one marked active again before the end date is boosted again, without a migration or an extra update.
- **No Locations Table:** The location (`area`, `latitude`, `longitude`) is stored as columns on the announcement.
- **Binary Image Storage (`BYTEA`):** Images are stored directly in PostgreSQL (see ADR 007 in `decisions.md`). Listing endpoints (`GET /announcements`) load only photo metadata, never the image bytes; individual photos are retrieved via `GET /photos/{id}`.
- **Optional Coordinates:** In the database and the API, coordinates are optional and `area` is mandatory. If coordinates are provided, both latitude and longitude must be present together (`ck_announcement_coordinates`). The frontend form requires the user to pick a location on the map, but announcements created directly through the API can have no coordinates; they are left out of location searches and the map.
- **Conventions & Immutability:** 
  - Database schema uses strict `snake_case` (`contact_phone`, `pet_name`), mapping directly to `camelCase` in Java DTOs/Entities (`contactPhone`, `petName`).
  - Fixed domain attributes (`type`, `species`, `status`) use uppercase `VARCHAR` with SQL `CHECK` constraints to map cleanly to Spring Boot Java Enums.
  - Merged Flyway migrations must never be altered. Any subsequent schema updates must be introduced via a new migration; the next version is `V12`. SQL and Java migrations share version numbers, and the CI migration guard only checks SQL files, so check Java migrations by hand.

---

## 5. How to Run & Connect to PostgreSQL

### Local Setup
1. **Environment Configuration:**
   Copy the environment template:
   ```bash
   cp .env.example .env
   ```
   > **Note:** `.env` is ignored by Git and must never be committed.

2. **Start Database Container:**
   ```bash
   docker compose up -d
   ```

3. **Health Check:**
   Confirm that the container is healthy:
   ```bash
   docker compose ps
   ```
   *(The `STATUS` column should indicate `healthy`).*

4. **Launch Backend:**
   Start the Spring Boot backend (`./mvnw spring-boot:run`). Flyway will automatically execute migrations and load seed data on startup.

### Connection Credentials
For GUI clients (IntelliJ Database Tool, DBeaver, pgAdmin) or direct connections:
- **Host:** `localhost`
- **Port:** `5432` *(or `5433` if fallback `DB_PORT=5433` is configured)*
- **Database:** `safepaws`
- **User:** `safepaws`
- **Password:** Configured in your local `.env` file (`DB_PASSWORD`)

### Lifecycle Commands
| Task | Command | Description |
|---|---|---|
| **Stop Database (Retain Data)** | `docker compose down` | Stops containers while preserving database volume data. |
| **Reset Database (Wipe & Re-seed)** | `docker compose down -v` | Wipes the volume data; Flyway recreates tables and seeds data on the next backend boot. Do this on the demo laptop shortly before a demo, so the demo dates are recent and anything added by hand is removed. |
| **Port Conflict Resolution** | Set `DB_PORT=5433` in `.env` | Use when local PostgreSQL is already occupying port `5432`. |