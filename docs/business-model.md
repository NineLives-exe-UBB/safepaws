# Business Model

How SafePaws could pay for itself while helping people find their pets for free. Everything that helps a pet get home stays free; money only comes from optional extras.

**Everything below is a demo.** No real payment is ever made: boosts and card tag orders are paid with the test cards of `V10` (see `usage-guide.md`), donations only show a card form and say thank you, and the partners are fictional.

| Source | Price | Status on `main` |
|---|---|---|
| [Free features](#what-stays-free) | 0 | Implemented |
| [Boost](#boost) | 9.99 lei for 7 days | Implemented (demo payment) |
| [SafePaws Tag](#safepaws-tag) | from 29 lei per tag | Ordering implemented (demo payment or cash on delivery); scanning the tag is planned |
| [Partner banners](#partner-banners) | – | Demo only: fictional partners, no contracts |
| [Donations](#donations) | 10, 25 or 50 lei | Demo only: no payment |

---

## What stays free

Everything needed to find a pet is free, with or without an account:

- Browsing, filtering and searching the announcements, on the list and on the map.
- Posting and editing an announcement, with up to 5 photos, the place on the map and an optional reward.
- The printable PDF poster with the QR code.
- Messages between users, without showing a phone number.
- "I saw it here" sightings and the trail on the map.
- Notifications for new announcements in your area.
- Sharing an announcement, and the profile.

The **reward** a lost pet's owner can offer (1 to 10000 lei) is only shown on the announcement. SafePaws does not take or handle that money.

## Boost

The owner of an active announcement can pay **9.99 lei** to show it **first in the list for 7 days** (`BoostService`, `POST /announcements/{id}/boost`).

- Boosted announcements come before the others whatever the sorting; within each group the chosen sorting still applies. The announcement gets a `Boosted` badge.
- After 7 days it goes back to its normal place by itself. While a boost is running it cannot be bought again (`400 This announcement is already boosted`); once it has ended, a new boost starts a new 7 days from the new payment.
- A boost only counts while the announcement is active: a resolved announcement is not shown first and loses the badge, even before its 7 days end. Marked active again in time, it is boosted again until the same end date.
- Only the owner, and only an `ACTIVE` announcement.
- Paid by card (demo cards only). The payment is saved with the last 4 digits of the card, never the full number or the CVC.
- An optional confirmation email is sent (to Mailpit when running locally).

**Status:** implemented, with the demo payment service.

## SafePaws Tag

A collar tag with the pet's name and a QR code, ordered on `/tag` and `/tag/checkout` (`TagOrderService`, `POST /tag-orders`). The prices are calculated by the backend, never taken from the request.

| Item | Price (lei) |
|---|---|
| One tag with the pet's name, **round** shape and **silver** color | 29 |
| **Bone** or **Heart** shape | +5 per tag |
| **Pink** or **Turquoise** color | +4 per tag |
| **Gold** color | +8 per tag |
| Shipping | 15 per order |
| Cash on delivery fee | 5 per order, only for cash on delivery |

- Price per tag = 29 + shape + color; subtotal = price per tag × quantity (1 to 5); total = subtotal + 15 + the cash on delivery fee.
- Example: 2 gold heart tags paid by card cost (29 + 5 + 8) × 2 + 15 = **99 lei**. One round silver tag paid on delivery costs 29 + 15 + 5 = **49 lei**.
- Payment by demo card (charged before the order is saved) or cash on delivery. The order gets a number like `SP-2026-0001` and an estimated delivery of 3–5 working days, with an optional confirmation email.

**Status:**
- **Implemented:** choosing the tag, the prices, the checkout, saving the order, the demo card payment and the confirmation email.
- **Planned for the final version:** the full scan flow. Today the QR code on a tag does not lead anywhere yet: there is no page that opens when a tag is scanned and no way to write to the owner from it. The tags are not produced or shipped.

## Partner banners

Banners of partners (a vet clinic, a pet shop, an animal shelter and a grooming salon) are shown on both sides of every page on wide screens (`components/partner-banners`). One banner is shown on each side at a time, and they change every 8 seconds. In a real version, local pet businesses would pay to be shown there.

**Status:** demo only. The partners are fictional, the banners are images without links, and nothing is paid or counted.

## Donations

The **Support our platform** page (`/support`, in the footer) explains what the money would pay for (servers, posters, shelters) and has **10 lei**, **25 lei** and **50 lei** buttons. Choosing an amount opens a card form (the holder name filled in with the display name when logged in), and **Donate <amount> lei** thanks the user. It also links to the SafePaws Tag.

**Status:** demo only, in the frontend only. Any card in the right format is accepted, nothing is sent to the backend, no payment is made and nothing is saved: the page says `Thank you for your donation of <amount> lei! This is a demo, so no money was taken.`