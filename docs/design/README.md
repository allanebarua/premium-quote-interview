# Design: travel cover

Mockup: [`screens.html`](screens.html) (open it in a browser; it uses the app's real `web/src/assets/main.css`). Built from [`../contract.md`](../contract.md).

## Screens

| # | Route | Screen | States shown |
|---|-------|--------|--------------|
| 1 | `/` (also `/quotes/new`) | Get a quote | filled form; API validation errors + submitting |
| 2 | `/quotes/:id` | Your quote | Quoted (with 65+ surcharge), Expired, Bought, Cancelled |
| 3 | `/policies` | Bought policies | list, empty |

Loading, network-error and not-found states use the existing `AsyncState` component and aren't drawn.

## Flow

```
Get a quote ──submit──▶ Your quote (Quoted) ──Buy──▶ Your policy (Bought) ──▶ Policies
                              │
                              ├─Cancel (confirm)──▶ Cancelled ──▶ Get a new quote
                              └─7 days pass──────▶ Expired ──▶ Get a new quote (prefilled) / Cancel
Header: Get a quote · Policies
```

## Decisions

- **The price is the hero.** The quote screen leads with the premium in large type, with the sum written out underneath (`KES 350.00 × 10 days × 1.5 (age 65+)`) so the traveller can check it. The `× 1.5` part only appears when it applies.
- **Regions are radio cards, not a dropdown.** There are only three, and each card shows its daily rate, so the traveller sees the price driver before submitting.
- **The 65+ rule is stated on the form**, so the surcharge isn't a surprise on the quote.
- **Trip length shows under the end date** ("10 days, counting both start and end dates"), which explains the inclusive count before it shows up in the price.
- **Date pickers set `min`** (start: today; end: the day after start). The server still validates; this just steers.
- **The Buy button repeats the amount** ("Buy for KES 5,250.00"), so there's no doubt what's being paid. Cancel is the secondary style and asks to confirm.
- **Expiry is always visible**: "Valid until … · 7 days left" while quoted; a warning panel once expired, with "Get a new quote" as the main way out.
- **Bought turns the page into a policy**: the heading changes to "Your policy" and the policy number is large and in a monospaced font, since people read it out over the phone.
- **Status badge tones** (existing `StatusBadge`): Quoted = info, Bought = success, Expired = warning, Cancelled = neutral.
- **Policies table** uses `.table-wrap` so it scrolls sideways on phones; amounts and days are right-aligned; each policy number links to its quote.
- **No new colours.** Everything uses the existing CSS variables and badge palette. The success/warning/neutral notice panels reuse the badge colours.
- **Brand text** changes from "Assessment App" to "Travel Cover" in the header.
