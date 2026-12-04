"""Refreshes the store tables and store counts in README.md from recipes/stores.json.
Run after gen_stores.py. Only the "## Stores" tables and the counts are rewritten; the rest of README.md is kept."""
import json
import re

d = json.load(open("recipes/stores.json"))
stores = d["stores"]
cats = {c["id"]: c["nameEn"] for c in d["categories"]}
PAY = {"deema": "deema", "taly": "Taly"}


def row(s):
    search = "↗ opens the store" if s["method"] == "LINK_ONLY" else "✅ in results"
    pay = " + ".join(PAY.get(p, p) for p in s.get("payLater", []))
    return (f"| [{s['nameEn']}]({s['homepage']}) | {s['nameAr']} | {search} | {pay} | "
            f"{', '.join(cats.get(c, c) for c in s['categories'])} |")


def table(title, group):
    rows = [row(s) for s in stores if s["group"] == group]
    return (f"### {title} ({len(rows)})\n\n| Store (website) | الاسم | Search | Pay later | Categories |\n"
            "|---|---|---|---|---|\n" + "\n".join(rows) + "\n\n")


readme = open("README.md").read()
start = readme.index("### In Kuwait (")
end = readme.index("**↗ opens the store:**")
readme = readme[:start] + table("In Kuwait", "LOCAL") + table("Ships to Kuwait", "INTERNATIONAL") + readme[end:]
n = len(stores)
readme = re.sub(r"\b\d+ Kuwaiti and international stores", f"{n} Kuwaiti and international stores", readme)
readme = re.sub(r"\*\*(\{n\}|\d+) stores\*\* \(was 56\)", f"**{n} stores** (was 56)", readme)
open("README.md", "w").write(readme)
print(f"README ok: {n} stores, {sum(1 for s in stores if s.get('payLater'))} with pay later")
