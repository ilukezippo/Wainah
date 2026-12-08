# Changelog

## 1.2 — 2026-12-08

- **Faster search:** 12 stores no longer open a hidden browser page (eMarket, Chips, Go Fresh, Cavaraty, GameWavez, Hadafy, GameSpot read directly; City Hypermarket, Sheeel, Best, AX Store, SAF Kuwait through their product data feeds)
- **Faster in-app-browser stores:** results are read as soon as prices show, and trackers, ads, fonts and video are not loaded; 8 stores load at once (was 5)
- **Search timer** and spinner next to "Searching…"; the store status list shows the slowest stores first, with each store's time
- **Filters and Sort are separate:** Filters on the left, a Sort menu on the right
- **Store filter** now first in Filters and open: tick stores, All / None, With results, find a store
- **New Honey category** (The 3 Beez, Mujeza)
- Store categories re-checked against each store's own menu: 66 stores added to every category they sell in (e.g. Taw9eel, Lulu, Snoonu, Be3ah, Sheeel)
- **Saved: "Check now"** runs the price-alert check right away and says what it found
- Long-press a result → **Open picture**; a missing picture and a picture that failed to load look different, and tapping a failed picture shows its address and the error
- New stores: RMS KPC (PC parts), Xmart Mobiles, WiFi Games, Alwan, MobiCrown, Yeeb (groceries), Snoonu, The 3 Beez, Mujeza, Ginza Market, SAF Kuwait
- CazaSouq moved to "Ships to Kuwait"
- Fixed: a store's "Most popular" side box showed the same product twice (Kash5a)
- Fixed: pictures are no longer asked for as AVIF, which some phones could not show; Stardust pictures now come from its product data feed
- Fixed: Jarir (and other slow stores) sometimes missing: the app waits until the store's results appear instead of a fixed 1.5 s
- Fixed: stores far down the in-app browser line timed out before their turn (MobiCrown, Yeeb, Snoonu, SAF, CazaSouq and more)
- Fixed: Jarir showed the "You saved" amount as the price, and the brand logo instead of the product photo
- Fixed: prices written "35 000 KWD" read as 0 (Snoonu); a "-1.000 KD" sale badge read as the price (MobiCrown)
- Fixed: WiFi Games found no products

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
