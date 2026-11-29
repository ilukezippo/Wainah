"""Regenerates README.md from recipes/stores.json. Run after gen_stores.py."""
import json
d = json.load(open("recipes/stores.json"))
how = {"API": "Store's search data (fast)", "HTML": "Reads search page (falls back to hidden browser)",
       "WEBVIEW": "Hidden browser", "LINK_ONLY": "Opens the store (not in combined results)"}
cats = {c["id"]: c["nameEn"] for c in d["categories"]}
rows = "\n".join(
    f"| {s['nameEn']} | {s['nameAr']} | {'Local' if s['group'] == 'LOCAL' else 'Ships to Kuwait'} | {how[s['method']]} | {', '.join(cats.get(c, c) for c in s['categories'])} |"
    for s in d["stores"])
open("README.md", "w").write(f"""# Wainah · وينه؟

**Where is it?** Every Kuwait online store in one Android app. Browse any store, or search them all at once and get one
live list — photo, price in KWD, store, stock — that you can sort and filter. Results appear as each store answers.

- Search **products** across all stores, or search for a **store** by name (English or Arabic)
- Category tabs: {", ".join(c["nameEn"] for c in d["categories"])}
- Sort by best match or price · filter by in-stock, local / international, price range, store, exact match
- English & Arabic (full right-to-left) · Dark / Light / System theme
- The store list lives in [`recipes/stores.json`](recipes/stores.json) and is downloaded at startup, so stores can be added or fixed without a new app version
- Update check on startup (daily) and in Settings

> Wainah is an independent price-finding app. It is not affiliated with, endorsed by, or sponsored by any of the stores listed.

## Download
Get the latest APK from [Releases](https://github.com/ilukezippo/Wainah/releases/latest).

## Stores ({len(d['stores'])})

| Store | الاسم | Group | How it's searched | Categories |
|---|---|---|---|---|
{rows}

## Adding or fixing a store
Edit `tools/gen_stores.py`, run `python3 tools/gen_stores.py && python3 tools/gen_readme.py`, bump `version` in the
generated file when publishing, commit. Stores without `fields` are read automatically (the app finds product cards by
their prices). For a misread store, add `fields` with CSS selectors (`"img.photo@src"` reads an attribute) or point
`method` at the store's JSON search.

## Build
`./gradlew :app:assembleRelease :app:bundleRelease` with `WAINAH_KEYSTORE` and `WAINAH_KEY_PASS` set. JDK 17+, Android SDK 36.
""")
print("README ok")
