# Contract: Travel insurance quotes

A traveller enters their details, gets a priced quote, then buys or cancels it. A quote can only be bought within 7 days of being created.

Shared conventions (paths, camelCase, enums as UPPER_CASE names, problem+json errors, `X-Request-Id`) are in the root `CLAUDE.md` and apply here.

## Assumptions to confirm

The brief leaves these open. The defaults below are what both halves build against until changed.

| # | Question | Default |
|---|----------|---------|
| A1 | Daily rate per region | AFRICA `150.00`, EUROPE `350.00`, WORLDWIDE `600.00` (KES per day), confirmed |
| A2 | Currency | KES, shown as `KES 1,234.00` |
| A3 | How trip days are counted | Inclusive: 1 Dec → 3 Dec is 3 days. Since the end must be after the start, the shortest trip is 2 days |
| A4 | Which date the age is taken on | The trip start date (the age the traveller is when cover begins) |
| A5 | Longest trip | 365 days |
| A6 | Earliest start date | Today (server's date, `Africa/Nairobi`) |
| A7 | "Within 7 days" | Buyable while `now < createdAt + 7 days` (exactly 168 hours) |

## Entities

### Quote

| Field | Type | Required on create | Stored | Notes |
|-------|------|--------------------|--------|-------|
| `id` | long | server | yes | |
| `travellerName` | string | yes | yes | trimmed, 1–100 chars |
| `dateOfBirth` | date (`YYYY-MM-DD`) | yes | yes | |
| `startDate` | date | yes | yes | today or later |
| `endDate` | date | yes | yes | strictly after `startDate` |
| `region` | `Region` | yes | yes | |
| `regionRate` | decimal (2 dp) | server | yes | daily rate for the region at the time of quoting; stored, so later rate changes don't alter old quotes |
| `tripDays` | int | server | no | derived: A3 |
| `travellerAge` | int | server | no | derived: whole years on `startDate` (A4) |
| `ageLoading` | decimal | server | no | derived: `1.50` if `travellerAge >= 65`, else `1.00` |
| `premium` | decimal (2 dp) | server | yes | snapshot of the agreed price; see note below |
| `currency` | string | server | no | constant `"KES"`, not a column |
| `status` | `QuoteStatus` | server | yes | see below |
| `createdAt` | instant (ISO-8601 UTC) | server | yes | |
| `expiresAt` | instant | server | no | derived: `createdAt + 7 days` |
| `decidedAt` | instant \| null | server | yes | when bought or cancelled |
| `policyNumber` | string \| null | server | yes | set on purchase: `TRV-<year of purchase>-<quote id>`, e.g. `TRV-2026-42`; unique |

Derived fields are computed from the stored inputs whenever a quote is returned, so they can never disagree with the dates and date of birth they come from.

`premium` is the one calculated value that is stored, on purpose: it's the price the traveller was offered and paid. If the formula changes later (a new age band, a different surcharge), recalculating would quietly change the price of policies already sold. The quote keeps its own `regionRate` for the same reason.

### Enums

`Region`: `AFRICA`, `EUROPE`, `WORLDWIDE`

`QuoteStatus`:

| Status | Stored? | Meaning |
|--------|---------|---------|
| `QUOTED` | yes | created, still buyable |
| `BOUGHT` | yes | purchased; terminal |
| `CANCELLED` | yes | cancelled by the traveller; terminal |
| `EXPIRED` | no, derived | a stored `QUOTED` quote whose `expiresAt` has passed. Reported in responses so the UI doesn't have to compare clocks. |

Transitions:

```
QUOTED ──buy (before expiresAt)──▶ BOUGHT
QUOTED ──cancel─────────────────▶ CANCELLED
EXPIRED ──cancel────────────────▶ CANCELLED   (allowed: lets the traveller tidy up)
```

Everything else is a `409`: buying a BOUGHT, CANCELLED or EXPIRED quote; cancelling a BOUGHT or CANCELLED quote.

## Endpoints

### `POST /api/quotes`: create a quote

Request:

```json
{
  "travellerName": "Wanjiru Kamau",
  "dateOfBirth": "1958-03-14",
  "startDate": "2026-12-10",
  "endDate": "2026-12-19",
  "region": "EUROPE"
}
```

Response `201`, `Location: /api/quotes/1`:

```json
{
  "id": 1,
  "travellerName": "Wanjiru Kamau",
  "dateOfBirth": "1958-03-14",
  "startDate": "2026-12-10",
  "endDate": "2026-12-19",
  "region": "EUROPE",
  "regionRate": 350.00,
  "tripDays": 10,
  "travellerAge": 68,
  "ageLoading": 1.50,
  "premium": 5250.00,
  "currency": "KES",
  "status": "QUOTED",
  "createdAt": "2026-11-30T09:00:00Z",
  "expiresAt": "2026-12-07T09:00:00Z",
  "decidedAt": null,
  "policyNumber": null
}
```

Errors: `400` validation (with `errors.<field>`), `400` malformed JSON or unknown region.

### `GET /api/quotes/{id}`: one quote

Response `200`: the quote, shaped as above. Errors: `404`.

### `POST /api/quotes/{id}/purchase`: buy

No body. Response `200`: the quote with `status: "BOUGHT"`, `decidedAt` and `policyNumber` set.
Errors: `404`; `409` if the status isn't `QUOTED` (detail says which: already bought, cancelled, or expired on `<expiresAt>`).

### `POST /api/quotes/{id}/cancel`: cancel

No body. Response `200`: the quote with `status: "CANCELLED"`, `decidedAt` set.
Errors: `404`; `409` if already `BOUGHT` or `CANCELLED`.

Buy and cancel are actions rather than a `PATCH` of `status` because each has its own rules and side effects (expiry check, policy number), and a `POST` to a named action makes that explicit.

### `GET /api/policies`: list bought policies

Every quote with status `BOUGHT`, newest purchase first (`decidedAt` descending). Response `200`: a JSON array of quotes, shaped as above; `[]` when there are none. No paging for now.

There is no login, so this list is visible to anyone who can reach the app; it's meant as a staff view. Quotes that aren't bought have no list endpoint.

## Rules

### Validation (`400`, field in `errors`)

| Field | Rule | Boundary tests |
|-------|------|----------------|
| `travellerName` | not blank after trim; ≤ 100 chars | `""`, `"   "` → 400; 100 chars → 201; 101 → 400 |
| `dateOfBirth` | required; in the past | today → 400; yesterday → 201 |
| `startDate` | required; not in the past: today or later (A6) | yesterday → 400 `errors.startDate`; today → 201 |
| `endDate` | required; after `startDate` | `start − 1` → 400 `errors.endDate`; `start` → 400 `errors.endDate`; `start + 1` → 201 (2 days) |
| trip length | `tripDays ≤ 365` (A5) | 365 days → 201; 366 → 400 `errors.endDate` |
| `region` | required; one of the enum | missing → 400 `errors.region`; `"ASIA"` → 400 malformed |
| traveller age | age on `startDate` ≤ 120 | 120 → 201; 121 → 400 `errors.dateOfBirth` |

Cross-field failures are reported against `endDate` (or `dateOfBirth` for age) so the form can highlight one field.

### Premium

```
premium = regionRate × tripDays × ageLoading      (rounded HALF_UP to 2 dp)
ageLoading = 1.5 if travellerAge ≥ 65 on startDate, else 1.0
```

Money is `BigDecimal` throughout; rates are not floats.

| Case | Expect |
|------|--------|
| AFRICA, 2 days (shortest trip), age 30 | `300.00` |
| EUROPE, 10 days, age 64 | `3500.00` |
| EUROPE, 10 days, age 65 (birthday is the start date) | `5250.00` |
| EUROPE, 10 days, turns 65 the day *after* start | `3500.00` (age 64 on start date) |
| WORLDWIDE, 365 days, age 70 | `328500.00` |
| Born 29 Feb, start 28 Feb of a non-leap year | not yet had birthday that year (age counts up on 1 Mar) |

### Expiry

Expiry is checked on the server clock at purchase time; the clock is injectable (`java.time.Clock`) so tests can move it.

| `now` relative to `createdAt` | Buy |
|-------------------------------|-----|
| + 6 days 23:59:59 | 200 |
| + 7 days exactly | 409 expired |
| + 8 days | 409 expired |

`GET` reports `EXPIRED` at the same instant the purchase starts failing.

### Seed data

Four quotes created through the service: one `QUOTED` (age < 65), one `QUOTED` (age ≥ 65, shows the loading), two `BOUGHT` (so the policies list has more than one row to sort).

### Policies list

| Case | Expect |
|------|--------|
| no bought quotes | `200 []` |
| mix of QUOTED, CANCELLED, EXPIRED, BOUGHT | only BOUGHT returned |
| two bought | later `decidedAt` first |
| policy number | `TRV-2026-42` for quote 42 bought in 2026; year comes from the purchase instant in `Africa/Nairobi` |

## Screens

### 1. Get a quote (`/`, also `/quotes/new`)

- Form: full name, date of birth, trip start, trip end, region (three choices, each showing its daily rate).
- Date inputs set `min` (start: today; end: the day after start) so the picker steers the traveller; the server still enforces both rules.
- Live helper text under the dates: "10 days" once both are valid.
- "Get quote" submits; disabled while in flight. Field errors from `ApiError.fieldErrors` appear under each input; other errors (with request id) above the button.
- On success, navigate to the quote screen.

### 2. Your quote (`/quotes/:id`)

- Header: status badge (`QUOTED`, `BOUGHT`, `CANCELLED`, `EXPIRED`).
- Traveller and trip summary: name, date of birth and age on start date, dates, days, region.
- Premium breakdown, written out: `KES 350.00 × 10 days × 1.5 (age 65+) = KES 5,250.00`. The `× 1.5` line is shown only when it applies.
- "Valid until <expiresAt, local time>" and, while `QUOTED`, how long is left ("6 days left", "Expires today").
- Actions while `QUOTED`: **Buy** (primary) and **Cancel** (secondary, asks to confirm). Both disabled while a request is in flight.
- `EXPIRED`: no Buy; explains the 7-day limit and offers "Get a new quote" (prefilled with the same details) and Cancel.
- `BOUGHT`: confirmation panel with the policy number and purchase time; no actions.
- `CANCELLED`: says so, with "Get a new quote".
- A `409` from Buy/Cancel (e.g. it expired while the page was open) shows the server's message and reloads the quote so the status is current.
- Unknown id: not-found state with a link back to the form.

### 3. Policies (`/policies`)

- Linked from the app header.
- Table (scrolls sideways on phones): policy number, traveller, region, trip dates, days, premium, bought on.
- Each row links to the quote screen (`/quotes/:id`).
- Empty state: "No policies bought yet" with a link to the quote form. Loading and error states via `AsyncState` with retry.
