# Online Auction System — GUI v2 ("The Gavel House")

A fresh, light, premium auction-house Swing GUI for the Online Auction System.
**Only the presentation is new — every business rule is identical to the
original terminal program.** No network, no external libraries, plain JDK Swing.

## How to run

```bash
javac *.java
java Main                  # GUI — start here
java Main --terminal       # terminal version
java OnlineAuctionSystem   # terminal version (unchanged)
```

Requires Java 8 or newer. No `.bat` file is included — this project is
Linux/Mac only.

## What is new in v2

- **Look:** warm cream background, deep teal header, gold accents, terracotta
  for LIVE / ending-soon, white rounded cards, serif headings (Georgia).
- **Layout:** top header bar (logo, live clock, search box, user chip, Log Out)
  + tab bar (Auctions / My Bids / Sell an Item / Admin) + filter chips —
  no sidebar.
- **Animation:** animated splash screen (gavel, progress bar, fade-out),
  pulsing LIVE dots, live countdowns updating every second, time-left bars,
  hover lift on cards, sliding/fading toast notifications.
- **Features:** search by name / seller / ID, sort (Ending soon, Highest bid,
  Lowest price, Most bids), filters (All / Active / Ending soon < 24h /
  Closed), category chips, item detail dialog with bid history, quick-bid
  +5% / +10% buttons, custom bid field, demo payment dialog, bot simulation,
  My Bids view, Sell Item form with My Listings, Admin panel
  (Users / Items / Bids tables), Register + Forgot Password with OTP dialogs,
  Guest mode.

## Logins

| Who | Username | Password |
| --- | -------- | -------- |
| Admin | `admin` | `Admin@123` |
| Guest | — | (use "Continue as Guest" — browse only) |
| Everyone else | — | Register a new account, or log in with an account from `users.txt` |

## Rules (unchanged from the terminal version)

- **Files:** `users.txt` (`username,password,ROLE,email`), `items.txt`
  (`id,name,price,yyyy-MM-dd HH:mm,seller`), `bids.txt`
  (`itemId,itemName,bidder,amount`). The GUI reads and writes these exact formats.
- **Register:** username non-empty and no commas; valid email; password 8+
  with uppercase, lowercase, digit and special character; role Seller/Bidder;
  duplicate username/email rejected; email verified with a 4-digit OTP
  (3 attempts, valid 5 minutes).
- **Login:** `admin` / `Admin@123` is the admin; other accounts must match
  `users.txt`. Guests can only view auctions.
- **Bidding:** only Bidder accounts can bid; the item must exist and not be
  expired; the bid must be higher than the current highest bid. Payment is a
  **demo** (card / expiry / CVV fields + a 4-digit OTP shown on screen — no
  real money, no real SMS/email). After payment the GUI re-checks the deadline
  and the highest bid before saving, exactly like the terminal version.
- **Bots:** 1–5 demo bids per run, each +5% (minimum +$1), saved as
  `AuctionBot1` … `AuctionBot5`. No real money.
- **Selling:** only Seller accounts can list items. The ID must be unique,
  the price must be a number greater than 0, and the deadline
  (`yyyy-MM-dd HH:mm`) must be in the future.
- **Winners:** when a deadline passes, the highest bidder wins; with no bids
  the item is Unsold. Winners are shown on closed cards and in My Listings.
- **Default items:** when `items.txt` has no items, the program itself creates
  the five defaults — 101 Vintage Rolex Submariner Watch ($5000),
  102 Alienware Gaming Laptop ($2500), 103 Rare 19th Century Gold Coin
  ($1200), 104 Signed Lionel Messi Jersey ($800), 105 Sony Alpha A7 IV Camera
  ($1800) — with deadlines 2–6 days ahead.
- **Demo OTP / demo email:** there is no real email or SMS in this project.
  Every OTP is shown on screen inside a gold box labelled **DEMO**, and the
  simulated inbox message is also printed to the console, just like the
  terminal version.

## Files in this folder

- `AuctionGUI.java` — the new v2 GUI (added; the only new code file)
- `Main.java` — entry point: `java Main` starts the GUI (added; now a full
  start-up class — banner, Java check, look-and-feel, splash, `--terminal`)
- `README.md` — this file (added)
- The other 19 `.java` files + `users.txt` / `bids.txt` +
  `README.txt` / `README_EMAIL_SETUP.txt` / `PROJECT_PROPOSAL.txt` are the
  **original project files, byte-for-byte unchanged**. `items.txt` keeps the
  same 5 items, prices and sellers — only its deadlines were refreshed to
  2026-12-04 … 2026-12-08 (2–6 days ahead, exactly as the program's own
  default-item setup generates them), so the lots open LIVE on first launch.

## Notes

- The shipped `items.txt` deadlines are 2026-12-04 … 2026-12-08, so all five
  lots are LIVE on first launch. If they ever all pass, every lot shows as
  CLOSED with its winner; delete (or empty) `items.txt` and start the app
  again — the five default items are recreated with deadlines 2–6 days ahead.
- In the Admin → Users table, passwords are shown masked (`••••••••`) for
  safety; the terminal admin view prints the raw file. Everything else the
  admin sees is the same data.
- The time-left bar on each card shows the remaining time as a fraction of a
  7-day window (the default auctions run for 2–6 days).
