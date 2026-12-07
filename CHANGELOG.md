# Changelog

## 1.2 (coming)
- Fixed: missing pictures from stores whose servers sent AVIF images (Tbark); pictures are now asked for as WebP/PNG/JPEG.
- Fixed: a store's "Most popular" side box showed the same product twice (Kash5a).
- Long-press a result → Open picture; a missing picture and a picture that failed to load now look different.
- Fixed: Stardust Perfume results had no pictures (now read from its product data feed).
- Faster: 12 stores no longer open a hidden browser page (eMarket, Chips, Go Fresh, Cavaraty, GameWavez, Hadafy, GameSpot read directly; City Hypermarket, Sheeel, Best, AX Store, SAF Kuwait through their product data feeds).
- Spinner next to "Searching…"; the store status list shows the slowest stores first, with each store's time.
- Faster in-app-browser stores: results are read as soon as prices show (no waiting for pictures/trackers), and trackers, ads, fonts and video are not loaded.
- Saved: "Check now" runs the price-alert check right away and says what it found.
- Search timer: a live counter next to "Searching…" that stops when the search finishes; the store list shows each store's time.
- Filters and Sort are now separate: Filters on the left, a Sort menu on the right.
- New Honey category (The 3 Beez, Mujeza).
- Store categories re-checked against each store's own menu: 66 stores added to every category they sell in (e.g. Taw9eel, Lulu, Snoonu, Be3ah, Sheeel).

- New: RMS KPC (PC parts), Xmart Mobiles, WiFi Games, Alwan, MobiCrown, Yeeb (groceries), Snoonu, The 3 Beez, Mujeza, Ginza Market, SAF Kuwait
- Fixed: prices written "35 000 KWD" (space for the decimal point) read as 0 (Snoonu)
- Fixed: a "-1.000 KD" sale badge was read as the price (MobiCrown)
- CazaSouq moved to "Ships to Kuwait"
- **Store filter** now first in Filters and open: tick stores, All / None, With results, find a store
- Fixed: Jarir (and other slow stores) sometimes missing: the app now waits until the store's results have appeared instead of a fixed 1.5 s
- Fixed: stores far down the in-app browser line (47 stores, 5 at a time) timed out before their turn — MobiCrown, Yeeb, Snoonu, SAF, CazaSouq and more showed nothing
- Fixed: WiFi Games found no products (a page section named "…_regular" made every price look like an old price)
- Faster: 8 stores load in the in-app browser at once (was 5)
- Fixed: Jarir showed the brand logo or no picture on some cards
- Fixed: Jarir showed the "You saved" amount as the price, and the brand logo instead of the product photo

## 1.1 — 2026-12-05

- **163 stores** (was 56), with deema / Taly pay-later info for 44 of them
- **Perfumes category** with 18 stores
- New perfume stores: The Perfume Smell, Perfumes Kuwait, Alshaya Perfumes, Details, CZAR, Ajmal, Wholesale KW, Stardust, Reef, Swiss Arabian, Sedra, Mubkhar, and Lattafa (ships from the UAE, prices converted from dirhams)
- Fixed: the "In stock" label broke into single letters beside long store names
- Fixed: product names with codes such as "&#8211;" from some stores
- New: CazaSouq (gaming PCs and parts)
- **Search on one screen:** editable search box, results under it, filters inline (no pop-ups); Back clears the results; changing category re-runs the search
- **Filters:** sort, in stock, exact match, local / international, pay later, price range (Arabic digits work), stores with search, All / None and result counts, **group the same product**, **hide accessories**
- **Saved items** (♡) with a daily **price-drop / back-in-stock notification**; Saved screen shows the latest price
- **Find in Wainah:** share a product link or name from another app to search every store
- **Recent searches**, long-press a result to share / copy / open in browser, **try failed stores again**
- **Stores tab:** grid or list view, sort by name, pin favourite stores
- Settings: search and All / None for enabled stores, price-alert switch
- Fixed: Arabic searches hid stores with English names (and the reverse); Arabic digits in searches
- Fixed: some results opened a category page instead of the product (PC Kuwait and other WooCommerce stores)
- Fixed: stores that stopped answering (NewTech, Tbark, Triple Oud, AlFouz, Ashyaa, Trikart); IT City needs its homepage first; And More stock; Golden Yarmouk results
- Fixed: "1 results" wording in English and Arabic
- Fixed: sale prices shown beside a crossed-out old price (Union Electronics) and the "د ك" price label
- Fixed: after updating, the new built-in store list now replaces an older downloaded one
- Weekly automatic test search of every store on GitHub

## 1.0 — 2026-11-29

- First release
- **Search every store at once:** 56 Kuwaiti and international stores, with live results as each store answers
- **Two kinds of search:** products across all stores, or a store by its English or Arabic name
- **Category tabs:** Electronics, Phones, Groceries, Fashion, Sports, Home & Furniture, Books & Office, Gaming, Beauty, Marketplaces
- **Sort and filter:** best match or price; in stock, local / international, price range, stores, exact match
- Unrelated results are dropped, prices shown in KWD with old prices crossed out, stock shown when the store says
- In-app store browser; stores that block apps open their own search
- Arabic and English, dark and light themes, splash screen
- Store list and app updates come from this GitHub page
