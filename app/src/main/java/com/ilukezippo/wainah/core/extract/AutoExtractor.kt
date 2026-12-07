package com.ilukezippo.wainah.core.extract

import com.ilukezippo.wainah.core.price.PriceParser
import com.ilukezippo.wainah.core.recipe.StoreRecipe
import com.ilukezippo.wainah.core.search.ProductResult
import com.ilukezippo.wainah.core.search.StockStatus
import org.jsoup.Jsoup
import org.jsoup.nodes.Element

/**
 * Finds product cards on any search-results page without store-specific selectors:
 * price-looking text → nearest ancestor holding a link and an image = card;
 * the most common card shape wins (drops header cart totals, banners, etc.).
 */
object AutoExtractor {
    // "د.ك", "د ك", "د. ك" — but not د+ك inside a word ("عندك", "دكان").
    private const val CUR = """(?:KWD|K\.?D\.?|(?<![\u0621-\u064A])د(?:[\s\u00A0]*\.[\s\u00A0]*|[\s\u00A0]+)ك(?![\u0621-\u064A])|دينار)"""
    // "35 000 KWD" (Snoonu, Ajmal's home page) writes 35.000 with a space for the decimal point.
    private const val NUM = """(?:[\d٠-٩]{1,4}[ \u00A0\u202F][\d٠-٩]{3}(?![\d٠-٩])|[\d٠-٩][\d.,٫٬]*)"""
    // [\s\u00A0\u202F]: Odoo shops (WiFi Games) put a non-breaking space before "KD", which \s does not cover.
    private val price = Regex("""(?i)(?<![A-Za-z])$CUR[\s\u00A0\u202F]*$NUM|$NUM[\s\u00A0\u202F]*$CUR(?![A-Za-z])""")
    private val skipImg = Regex("""(?i)placeholder|\.svg|icon|logo|wishlist|badge|sprite|loader|spinner|blank\.|label|ribbon|sticker|campaign|/tag|flag""")
    private val outOfStock = Regex("""(?i)out of stock|sold out|unavailable|غير متوفر|نفذ|نفدت""")
    private val inStock = Regex("""(?i)add to cart|add to bag|add to basket|buy now|in stock|available|أضف|اضف|اشتر|متوفر""")
    // Whole-word class match: "old" must not hit Tailwind's "font-extrabold"/"bold".
    private val oldPriceSel = "s, del, strike, [class~=(?i)(^|[\\s_-])(old|was|compare\\w*|strike\\w*|line-through|regular|before)([\\s_-]|$)]"
    private val savedLabel = Regex("""(?i)^\s*(you\s+)?sav(e|ed|ing|ings)\b|وفرت|توفير""")
    private val lazyAttrs = listOf("data-src", "data-lazy-src", "data-original", "src", "data-srcset", "srcset")

    fun extract(html: String, baseUrl: String, recipe: StoreRecipe): List<ProductResult> {
        val doc = runCatching { Jsoup.parse(html, baseUrl) }.getOrNull() ?: return emptyList()
        doc.select("script, style, noscript, svg").remove()
        val priceNodes = doc.body()?.select("*").orEmpty().filter { priceTextOf(it) != null }
        val cards = LinkedHashSet<Element>()
        for (p in priceNodes) {
            var e: Element? = p
            var depth = 0
            while (e != null && depth < 12 && e.tagName() != "body") {
                if (e.text().length > 900) break
                val hasLink = (e.tagName() == "a" && e.hasAttr("href")) || e.selectFirst("a[href]") != null
                if (hasLink && e.selectFirst("img") != null) { cards.add(e); break }
                e = e.parent(); depth++
            }
        }
        val candidates = cards.filter { c -> c.closest("header, nav, footer") == null && cards.none { o -> o !== c && c.isAncestorOf(o) } }
        if (candidates.isEmpty()) return emptyList()
        val groups = candidates.groupBy(::signature)
        val best = groups.values.maxBy { it.size }
        val chosen = if (best.size >= 2) best else candidates
        return dedupe(chosen.mapNotNull { toResult(it, recipe) })
    }

    /** The current-price text of [e], or null: the innermost element with a price that is not an old price.
     *  "<p><s>15 KD</s>11.500 KD</p>" counts too — its own text beside the crossed-out price. */
    /** An old price is the element itself or a near wrapper (<s>, class "old-price"…). Not a far ancestor: WiFi Games
     *  wraps its whole grid in <section class="o_wsale_products_opt_name_color_regular">. */
    private fun isOldPrice(e: Element): Boolean {
        var p: Element? = e
        // …and small: a crossed-out price box holds a price or two, never a whole product grid.
        repeat(4) { if (p == null || p.tagName() == "body") return false; if (p.`is`(oldPriceSel) && p.text().length <= 60) return true; p = p.parent() }
        return false
    }

    private fun priceTextOf(e: Element): String? {
        val t = e.text()
        if (t.length > 40 || !price.containsMatchIn(t) || isOldPrice(e)) return null
        // "-1.000 د.ك" (MobiCrown sale badge) is a discount, not the price.
        if (t.trimStart().firstOrNull() in setOf('-', '−', '–')) return null
        // "You saved KD 1.400" (Jarir) is a discount, not the price.
        if (savedLabel.containsMatchIn(t) || e.parents().take(6).any { savedLabel.containsMatchIn(it.ownText()) }) return null
        if (e.children().none { price.containsMatchIn(it.text()) }) return t
        return e.ownText().takeIf { price.containsMatchIn(it) }
    }

    private fun Element.isAncestorOf(other: Element): Boolean {
        var p = other.parent()
        while (p != null) { if (p === this) return true; p = p.parent() }
        return false
    }

    private fun signature(e: Element): String {
        val p = e.parent()
        return e.tagName() + "." + e.classNames().sorted().joinToString(".") +
            "<" + (p?.tagName() ?: "") + "." + (p?.classNames()?.sorted()?.joinToString(".") ?: "")
    }

    private val notProductLink = Regex("""/(product-category|product_cat|category|categories|tag|tags|brand|brands|collections?)(/|$)|[?&](add-to-cart|add_to_wishlist|wishlist)=""", RegexOption.IGNORE_CASE)

    private val isProductPath = Regex("""/(products?|p)/""", RegexOption.IGNORE_CASE)
    private val cartLink = Regex("""[?&](add-to-cart|add_to_wishlist|wishlist)=""", RegexOption.IGNORE_CASE)

    /** The card's link to the product: not a category/tag/cart link; preferably the one around the picture or title. */
    private fun productLink(card: Element): Element? {
        val all = card.select("a[href]").filter { val h = it.attr("href"); h.isNotBlank() && !h.startsWith("#") && !h.startsWith("javascript") }
        val good = all.filter { a ->
            val h = a.attr("href")
            a.attr("rel") != "tag" && (!notProductLink.containsMatchIn(h) || (isProductPath.containsMatchIn(h) && !cartLink.containsMatchIn(h)))
        }
        return good.firstOrNull { it.selectFirst("img, h1, h2, h3, h4, h5, h6, picture") != null } ?: good.firstOrNull() ?: all.firstOrNull()
    }

    private fun toResult(card: Element, recipe: StoreRecipe): ProductResult? {
        val link = (if (card.tagName() == "a") card else productLink(card))
            ?.absUrl("href")?.takeIf { it.startsWith("http") } ?: return null
        val name = nameOf(card) ?: return null
        val priceText = card.select("*").firstNotNullOfOrNull { priceTextOf(it) }
        val p = PriceParser.parse(priceText?.let { price.find(it)?.value })
        val old = card.select(oldPriceSel).firstNotNullOfOrNull { PriceParser.parse(it.text()) }
            ?.takeIf { p != null && it > p }
        return ProductResult(
            storeId = recipe.id,
            name = name,
            price = p,
            oldPrice = old,
            currency = recipe.currency,
            imageUrl = imageOf(card, name),
            url = link,
            stock = stockOf(card),
        )
    }

    private val outClass = Regex("""(?i)^(outofstock|out-of-stock|out_of_stock|sold-?out|soldout)$""")
    private val inClass = Regex("""(?i)^(instock|in-stock|in_stock)$""")
    private val addAttr = Regex("""(?i)add.?to.?(cart|bag|basket)|addtocart|cart/add|quick.?add|add-cart|buy.?now|\bbtn-cart\b|أضف|اضف""")
    private val addText = Regex("""(?i)^(add|\+|buy|add \+|إضافة|اضافة|أضف|اضف|شراء)$""")
    private val addClass = Regex("""(?i)(^|[-_])(add|addtocart|add-to-cart|add_to_cart|cart-add|add-cart)([-_]|$)""")
    private val notAdd = Regex("""(?i)wish|compare|fav|review|address""")
    private const val BUTTONS = "button, a, input[type=submit], input[type=button], [role=button], form"

    /** Card plus wrapping elements that hold no other product (the add button often sits beside the link). */
    private fun scopes(card: Element): List<Element> {
        val out = mutableListOf(card)
        var e = card
        repeat(3) {
            val p = e.parent() ?: return out
            // A sibling shaped like us means p is the product list itself: stop before it.
            if (p.tagName() == "body" || p.children().any { it !== e && it.tagName() == e.tagName() && (it.classNames() == e.classNames() || it.classNames().intersect(e.classNames()).isNotEmpty()) }) return out
            out.add(p); e = p
        }
        return out
    }

    /** Out-of-stock signals win (so "Unavailable"/"غير متوفر" aren't read as "available"/"متوفر"). */
    private fun stockOf(card: Element): StockStatus {
        val scope = scopes(card)
        val top = scope.last()
        val text = top.text()
        val classes = scope.flatMap { it.classNames() } + top.select("[class]").flatMap { it.classNames() }
        val avail = top.select("[itemprop=availability]").joinToString(" ") { it.attr("href") + it.attr("content") }
        val buttons = top.select(BUTTONS)
        fun attrs(b: Element) = b.attributes().joinToString(" ") { it.key + "=" + it.value }
        val addButtons = buttons.filter { b -> addAttr.containsMatchIn(attrs(b)) || addText.matches(b.ownText().trim()) || addText.matches(b.text().trim()) }
        return when {
            outOfStock.containsMatchIn(text) || classes.any(outClass::matches) || avail.contains("OutOfStock") -> StockStatus.OUT_OF_STOCK
            addButtons.isNotEmpty() && addButtons.all { it.hasAttr("disabled") || it.attr("aria-disabled") == "true" } -> StockStatus.OUT_OF_STOCK
            inStock.containsMatchIn(text) || classes.any(inClass::matches) || avail.contains("InStock") || addButtons.isNotEmpty() ||
                classes.any { addClass.containsMatchIn(it) && !notAdd.containsMatchIn(it) } ||
                top.getAllElements().any { addText.matches(it.ownText().trim()) } -> StockStatus.IN_STOCK
            else -> StockStatus.UNKNOWN
        }
    }

    private fun good(s: String?): String? = s?.trim()?.takeIf {
        it.length >= 3 && !price.containsMatchIn(it) && it.any(Char::isLetter) && !Regex("(?i)placeholder|image \\d").matches(it)
    }

    private fun nameOf(card: Element): String? = rawName(card)?.let(::undouble)

    /** "NameName" or "Name Name" (a title repeated in a child span) becomes "Name". */
    private fun undouble(s: String): String {
        val t = s.trim()
        val half = t.length / 2
        if (t.length >= 6 && t.length % 2 == 0 && t.substring(0, half) == t.substring(half)) return t.substring(0, half).trim()
        if (t.length % 2 == 1 && t[half] == ' ' && t.substring(0, half) == t.substring(half + 1)) return t.substring(0, half).trim()
        return t
    }

    private fun rawName(card: Element): String? {
        card.select("h1[title],h2[title],h3[title],h4[title],[data-qa*=name][title]").firstNotNullOfOrNull { good(it.attr("title")) }?.let { return it }
        card.select("h1,h2,h3,h4,h5,h6").firstNotNullOfOrNull { good(it.text()) }?.let { return it }
        card.select("[class*=title],[class*=name],[itemprop=name]").firstNotNullOfOrNull { good(it.text()) }?.let { return it }
        card.select("a[title]").firstNotNullOfOrNull { good(it.attr("title")) }?.let { return it }
        card.select("a").mapNotNull { good(it.ownText()) }.maxByOrNull { it.length }?.let { return it }
        val leaves = card.select("*").filter { it.children().isEmpty() }.mapNotNull { good(it.text()) }
            .filterNot { outOfStock.containsMatchIn(it) }
        leaves.maxByOrNull { it.length }?.let { return it }
        return card.select("img[alt]").firstNotNullOfOrNull { good(it.attr("alt")?.substringBefore(" - Image")) }
    }

    private val iconWords = Regex("""(?i)add to|compare|wishlist|cart|share|rating|star|/static/|icon|logo|badge|label|placeholder""")
    private val badgeAlt = Regex("""(?i)^\s*(new arrivals?|best ?seller|sale|offer|exclusive|online exclusive|hot deal|وصل حديثا|جديد|عرض|تخفيض)\s*$""")
    private val photoExt = Regex("""(?i)\.(jpe?g|png|webp|avif)(\?|$)|fmt=|/media/|/products?/|/catalog/""")

    /** Picks the product photo: scores each image instead of trusting order (badges, icons and labels come first on many sites). */
    /**
     * One result per product: side boxes ("Most popular") can repeat a card with "?ref=…" on its link.
     * Same address without the "?" part, same name and same price = same product; keeps the card that knows the stock,
     * then the plainer link.
     */
    fun dedupe(items: List<com.ilukezippo.wainah.core.search.ProductResult>): List<com.ilukezippo.wainah.core.search.ProductResult> =
        items.groupBy { Triple(it.url.substringBefore('?').substringBefore('#').trimEnd('/'), it.name.trim().lowercase(), it.price?.stripTrailingZeros()) }
            .values.map { same ->
                same.minWith(compareBy<com.ilukezippo.wainah.core.search.ProductResult> { if (it.stock == com.ilukezippo.wainah.core.search.StockStatus.UNKNOWN) 1 else 0 }
                    .thenBy { it.url.length })
            }

    private fun imageOf(card: Element, name: String): String? {
        val nameTokens = com.ilukezippo.wainah.core.results.tokens(name).filter { it.length >= 3 }.toSet()
        return card.select("img").mapIndexedNotNull { i, img ->
            val url = urlOf(img) ?: return@mapIndexedNotNull null
            val alt = img.attr("alt")
            if (skipImg.containsMatchIn(url) || badgeAlt.containsMatchIn(alt)) return@mapIndexedNotNull null
            // A brand logo (Jarir: alt "Anker" on a card for "Anker Zolo 10000 mAh") is never the product photo.
            val altTokens = com.ilukezippo.wainah.core.results.tokens(alt).filter { it.length >= 3 }
            if (altTokens.size == 1 && altTokens[0] in nameTokens && nameTokens.size >= 3) return@mapIndexedNotNull null
            var score = 0
            if (iconWords.containsMatchIn(alt)) score -= 5
            if (com.ilukezippo.wainah.core.results.tokens(alt).any { it in nameTokens }) score += 3
            if (img.hasAttr("srcset") || img.hasAttr("data-srcset") || img.attr("loading") == "lazy") score += 2
            if (photoExt.containsMatchIn(url)) score += 2
            Triple(score, -i, url)
        }.maxWithOrNull(compareBy<Triple<Int, Int, String>> { it.first }.thenBy { it.second })?.third
    }

    private fun urlOf(img: Element): String? {
        for (a in lazyAttrs) {
            // Only srcset lists sizes ("a.jpg 1x, b.jpg 2x"); other addresses may contain commas (".../fit=contain,width=380/...").
            val v = img.attr(a).trim()
            val raw = if (a.endsWith("srcset")) v.split(Regex(""",\s+""")).first().substringBefore(' ') else v
            if (raw.isBlank() || raw.startsWith("data:")) continue
            return when {
                raw.startsWith("//") -> "https:$raw"
                raw.startsWith("http") -> raw
                else -> runCatching { java.net.URI(img.baseUri()).resolve(raw).toString() }.getOrNull()
            }
        }
        return null
    }
}
