# Wainah · وينه؟

All Kuwait online stores in one Android app. Browse any store, or search them all at once and get one live list
(photo, price in KWD, store, stock) that you can sort and filter — results appear as each store answers, like flight-search sites.

- English & Arabic (full right-to-left), Dark / Light / System theme
- Category tabs (Electronics, Phones, Groceries, Fashion, …)
- Sort by price or best match · filter by in-stock, local/international, price range, store, exact match
- Store list lives in [`recipes/stores.json`](recipes/stores.json) and is downloaded at startup — add or fix a store without a new app version
- Update check on startup (daily) and in Settings

## Stores (37)

| Store | الاسم | Group | How it's searched | Categories |
|---|---|---|---|---|
| Xcite | اكسايت | Local | Store's search data (fast) | electronics, phones, gaming, home |
| Be3ah | بيعة | Local | Store's search data (fast) | electronics, phones |
| Yaboow | يابوو | Local | Opens store search (not in combined list) | marketplaces |
| Alfuhod | الفهود | Local | Hidden browser | gaming, electronics |
| 3R Store | عروض 3R | Local | Reads search page (falls back to hidden browser) | electronics, gaming, home |
| Blink | بلينك | Local | Store's search data (fast) | electronics, phones, home, marketplaces |
| Trikart | تراي كارت | Local | Hidden browser | electronics, phones |
| Zayoom | زيوم | Local | Store's search data (fast) | electronics, phones |
| Eureka | يوريكا | Local | Hidden browser | electronics, phones, home |
| Next Store | نكست ستور | Local | Reads search page (falls back to hidden browser) | electronics, gaming |
| GulfStore | جلف ستور | Local | Store's search data (fast) | electronics, phones |
| Sanam | سنام | Local | Reads search page (falls back to hidden browser) | marketplaces, home, beauty |
| Chips | تشيبس | Local | Hidden browser | electronics, phones |
| eMarket | إي ماركت | Local | Hidden browser | electronics, phones |
| Mobile 2000 | موبايل 2000 | Local | Store's search data (fast) | phones, electronics |
| OurShopee | أورشوبي | Local | Hidden browser | marketplaces, electronics, phones |
| MUJI | موجي | Local | Hidden browser | home, fashion, books-office, beauty |
| LuLu Hypermarket | لولو هايبر ماركت | Local | Reads search page (falls back to hidden browser) | groceries, electronics, home, marketplaces, beauty |
| Andalus | الأندلس | Local | Reads search page (falls back to hidden browser) | electronics, home |
| Sun & Sand Sports | صن آند ساند سبورتس | Local | Reads search page (falls back to hidden browser) | sports, fashion |
| City Hypermarket | سيتي هايبر ماركت | Local | Hidden browser | groceries, home, electronics |
| Taw9eel | توصيل | Local | Reads search page (falls back to hidden browser) | marketplaces, electronics, home |
| Future Store | فيوتشر | Local | Store's search data (fast) | phones, electronics |
| WiBi | وي بي | Local | Store's search data (fast) | electronics, phones, home |
| Web Store | ويب ستور | Local | Store's search data (fast) | phones, electronics |
| IT City | آي تي سيتي | Local | Hidden browser | electronics, phones, gaming |
| COS | كوس | Local | Hidden browser | fashion |
| Jarir Bookstore | مكتبة جرير | Local | Hidden browser | books-office, electronics, phones, gaming |
| Pinoy Hyper | بينوي هايبر | Local | Store's search data (fast) | groceries |
| Sheeel | شيل | Local | Hidden browser | marketplaces, home, beauty |
| Geekay | جيكاي | Local | Reads search page (falls back to hidden browser) | gaming, electronics |
| Ashyaa | أشياء | Local | Store's search data (fast) | marketplaces, home |
| noon | نون | Ships to Kuwait | Hidden browser | marketplaces, electronics, phones, fashion, beauty, home |
| Ubuy | يوباي | Ships to Kuwait | Hidden browser | marketplaces, electronics |
| Amazon | أمازون | Ships to Kuwait | Opens store search (not in combined list) | marketplaces, electronics, books-office |
| Temu | تيمو | Ships to Kuwait | Opens store search (not in combined list) | marketplaces, fashion, home |
| SHEIN | شي إن | Ships to Kuwait | Opens store search (not in combined list) | fashion, beauty, home |

## Adding or fixing a store
Edit `tools/gen_stores.py`, run `python3 tools/gen_stores.py`, bump `version` in the generated file if publishing, commit.
Stores without `fields` are read automatically (the app finds product cards by their prices). For a misread store, add
`fields` with CSS selectors (`"img.photo@src"` reads an attribute) or point `method` at the store's JSON search.

## Build
`./gradlew :app:assembleRelease` with `WAINAH_KEYSTORE` and `WAINAH_KEY_PASS` set. JDK 17+, Android SDK 35.
