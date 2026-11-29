# Kuwait Stores App — Design

**Date:** 2026-11-28 · **Status:** awaiting Mubarak's approval
**Working name:** *Dawwar* (دوّر — "look around / search") — my suggestion, easy to change.

## 1. Intent

One Android app that gathers every Kuwaiti online store (plus international stores that ship to Kuwait) in one place. Two jobs:

1. **Browse** — pick any store from a list and visit it inside the app.
2. **Search everywhere** — type a product once and see, in one combined list, which stores sell it, at what price, and whether it's in stock — then sort and filter that list.

Success = typing "PS5" and, within seconds, seeing a live-growing list of every store's offers that can be sorted by cheapest and filtered to in-stock only.

## 2. Goals / non-goals / anti-goals

**Goals (v1.0)**
- Store directory (local + "ships from outside"), each opens in an in-app browser.
- Text search across all stores at once, results stream in as each store answers (flight-site style).
- Each result: product photo, name, price (KWD), store, stock status.
- Sort: price low→high / high→low, relevance, store.
- Filter: in-stock only, price range, by store, local vs international.
- **Category tabs** (All, Electronics, Phones, Groceries, Fashion, Sports, Home & Furniture, Books & Office, Gaming, Beauty, Marketplaces). A store can belong to several categories. The selected tab filters the store grid and limits the search to that category's stores (All = every store). Categories come from the online store list, so they can be changed without an app update.
- Tap a result → opens the product page in the in-app browser to buy there.
- Store list + "how to read each store" lives online (GitHub) so stores can be added/fixed without a new APK.

**Non-goals (v1.0)**
- Photo search (Google-Lens style) — dropped for now; architecture leaves room for it (it would just produce a text query).
- Checkout, accounts, carts, price alerts, price history.

**Anti-goals** (failure even if it "works")
- A list so slow nothing shows until every store answers.
- Results full of junk (cases/cables when searching a phone) burying the real item.
- Needing a server or paid service to run.

## 3. Constraints

- No shared API across stores; each store is read individually from the phone.
- Amazon, Temu, Shein (and possibly Noon) actively block automated reading — they may only be available as "open search in store" shortcuts. Best-effort, no promise.
- Store websites change; a store can break any day — the fix path must not require a release.
- Free to run, no backend.

## 4. Approaches considered

| | Approach | Trade-off |
|---|---|---|
| **A ✅ chosen** | Phone queries every store directly, guided by an online "recipe" file per store | Free, no server; a few seconds per search; recipes need maintenance |
| B | Own server (e.g. luke-pc) scrapes and returns results | Fast, central fixes; needs an always-on reachable server — bad for public release |
| C | Hidden browser pages per store, read rendered page | Gets past some blocking; too slow/heavy for 35 stores — **kept only as fallback** for stubborn stores |

Mubarak chose A (with C as fallback).

## 5. How it works

### 5.1 Store recipes (`stores.json` on GitHub)
One entry per store, e.g.:
```
id, name_en, name_ar, logo, homepage, group (local | international),
currency, method (api | html | webview | link_only),
search_url template ("https://…/search?q={query}"),
how to read: name, price, old price, image, link, in-stock
enabled, recipe_version
```
- App ships with a bundled copy (works offline/first run), downloads the latest from GitHub at startup, caches it.
- Most local stores run on common platforms (Shopify, Magento, Salla, etc.) that expose search as clean data — those use `api`. Others use `html` (read the page), the hard ones `webview` (fallback C), and blocked ones `link_only` (shown as a "Search on Amazon ↗" button).
- Adding a store = adding an entry. Mubarak can add international shippers later the same way.

### 5.2 Live search (flight-site behaviour)
- Search fires to all enabled stores in parallel; each has a ~15 s timeout.
- **Results appear the moment each store answers**, merged into the list under the current sort.
- Progress bar + text: "Searching… 18 of 34 stores".
- Per-store status row (expandable): ✓ 12 results · ✓ no results · ⚠ failed · ↗ open in store.
- To stop the list jumping under your thumb: if you've scrolled down, new results don't reshuffle the view — a pill appears ("+9 new results") that re-sorts when tapped (Skyscanner/Kayak style).
- Sort/filter work while results are still arriving.
- Results cached ~10 min, so going back and forth doesn't re-search.

### 5.3 Result quality
- Relevance score: how many query words appear in the product name; results that match weakly sink to the bottom, and an "exact matches only" toggle hides them.
- Prices normalised to KWD; foreign-currency prices converted with a daily rate and labelled "≈".
- Stock: stores that report it show In stock / Out of stock; unknown is shown as unknown (not hidden by default by "in-stock only" — my call, togglable).

### 5.4 Screens
```
[Home]  search bar ─────────────────
        [All][Electronics][Phones][Groceries][Fashion]…  ← scrollable tabs
        Local stores   (grid of logos)
        Ships to Kuwait (grid of logos)

[Results] "iphone 16"   ▓▓▓▓▓░░ 25/34 stores
        Sort: Price ↑ ▾   [In stock] [Local] [Price range] [Stores ▾]
        ┌───────┬──────────────────────────┐
        │ photo │ iPhone 16 128GB Black    │
        │       │ 289.900 KWD   ~~299~~    │
        │       │ Xcite · In stock         │
        └───────┴──────────────────────────┘
        …
[Store browser] in-app browser, back/forward/share/open-in-Chrome
[Settings] theme (dark/light/system), language (EN/AR), enable/disable stores,
           check for update, about
```

### 5.5 Tech (my calls)
- Native **Kotlin + Jetpack Compose**, same as Grabbit.
- Networking: OkHttp + coroutines (parallel); HTML parsing: Jsoup; images: Coil; in-app browser: WebView.
- English + Arabic UI with right-to-left support.
- Startup + settings update check against GitHub releases (like LapFold); version stays **v1.0** until Mubarak says otherwise.
- Repo `ilukezippo/<name>` with recipes file in the same repo.

## 6. Decided by Mubarak
- Android app; store list as given (31 local + Noon, Ubuy, Amazon, Temu, Shein).
- Results show image, price, store; sortable by price; filter by availability "and so on".
- Live, flight-site-style results.
- Approach A with C fallback.
- Photo search deferred.

## 7. Left to the builder
- Which method (api/html/webview/link_only) each store actually needs — determined by inspecting each site.
- Exact relevance scoring tuning, timeout values, cache duration.
- Exchange-rate source (free, no key).
- Visual styling details.
