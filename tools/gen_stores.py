"""Generates recipes/stores.json (and the bundled copy). Edit this list, re-run, commit."""
import json, shutil
from urllib.parse import urlparse

CATS = [
 ("electronics","Electronics","إلكترونيات","devices"),("phones","Phones","هواتف","phone"),
 ("groceries","Groceries","بقالة","grocery"),("fashion","Fashion","أزياء","checkroom"),
 ("sports","Sports","رياضة","sports"),("home","Home & Furniture","المنزل والأثاث","chair"),
 ("books-office","Books & Office","كتب ومكتب","book"),("gaming","Gaming","ألعاب","gamepad"),
 ("beauty","Beauty","تجميل","spa"),("marketplaces","Marketplaces","متاجر شاملة","store"),
]

def logo(home): return f"https://www.google.com/s2/favicons?domain={urlparse(home).netloc}&sz=128"

def shopify(id, en, ar, home, cats):
    root = f"{urlparse(home).scheme}://{urlparse(home).netloc}"
    return dict(id=id, nameEn=en, nameAr=ar, homepage=home, group="LOCAL", method="API", categories=cats,
        searchUrl=root + "/search/suggest.json?q={query}&resources[type]=product&resources[limit]=10",
        fields=dict(items="resources.results.products", name="title", price="price", oldPrice="compare_at_price_max",
                    image="image", link="url", inStock="available", inStockTrue=["true"], linkPrefix=root))

def page(id, en, ar, home, url, method, cats, group="LOCAL"):
    return dict(id=id, nameEn=en, nameAr=ar, homepage=home, group=group, method=method, searchUrl=url, categories=cats)

S = [
 dict(id="xcite", nameEn="Xcite", nameAr="اكسايت", homepage="https://www.xcite.com/", group="LOCAL", method="API",
      categories=["electronics","phones","gaming","home"],
      searchUrl="https://www.xcite.com/api/algolia/proxy",
      headers={"Content-Type":"application/json","Origin":"https://www.xcite.com","Referer":"https://www.xcite.com/search"},
      postBody='{"requests":[{"indexName":"xcite_prod_kw_en_main","params":{"hitsPerPage":30,"page":0,"query":"{query}"}}],"operation":"search"}',
      fields=dict(items="results.0.hits", name="name", price="price", oldPrice="unmodifiedPrice", image="image_url",
                  link="slug", linkPrefix="https://www.xcite.com/", linkSuffix="/p", inStock="inStock", inStockTrue=["true"])),
 shopify("be3ah","Be3ah","بيعة","https://www.be3ah.com/",["electronics","phones"]),
 page("yaboow","Yaboow","يابوو","https://yaboow.com/en","https://yaboow.com/en","LINK_ONLY",["marketplaces"]),
 page("alfuhod","Alfuhod","الفهود","https://www.alfuhod.com/en-kw","https://www.alfuhod.com/en-kw/search?search={query}","WEBVIEW",["gaming","electronics"]),
 page("3roodq8","3R Store","عروض 3R","https://3roodq8.com/","https://3roodq8.com/products?search={query}","HTML",["electronics","gaming","home"]),
 shopify("blink","Blink","بلينك","https://www.blink.com.kw/",["electronics","phones","home","marketplaces"]),
 page("trikart","Trikart","تراي كارت","https://www.trikart.com/kwt_en/","https://www.trikart.com/kwt_en/catalogsearch/result/?q={query}","WEBVIEW",["electronics","phones"]),
 shopify("zayoom","Zayoom","زيوم","https://zayoom.com/",["electronics","phones"]),
 page("eureka","Eureka","يوريكا","https://www.eureka.com.kw/","https://www.eureka.com.kw/?instant_records%5Bquery%5D={query}","WEBVIEW",["electronics","phones","home"]),
 page("nextstore","Next Store","نكست ستور","https://www.nextstore.com.kw/","https://www.nextstore.com.kw/catalogsearch/result/?q={query}","HTML",["electronics","gaming"]),
 shopify("gulfstore","GulfStore","جلف ستور","https://gulfstore.com/",["electronics","phones"]),
 page("sanam","Sanam","سنام","https://kw.sanamstore.net/en","https://kw.sanamstore.net/en/search?q={query}","HTML",["marketplaces","home","beauty"]),
 page("chips","Chips","تشيبس","https://chipsorders.com/kw-en","https://chipsorders.com/kw-en/search?q={query}","WEBVIEW",["electronics","phones"]),
 page("emarket","eMarket","إي ماركت","https://www.emarketkw.com/","https://www.emarketkw.com/shop?search={query}","WEBVIEW",["electronics","phones"]),
 shopify("mobile2000","Mobile 2000","موبايل 2000","https://mobile2000.com/",["phones","electronics"]),
 page("ourshopee","OurShopee","أورشوبي","https://ourshopee.com/kuwait-en/","https://ourshopee.com/kuwait-en/search-result/{query}/","WEBVIEW",["marketplaces","electronics","phones"]),
 page("muji","MUJI","موجي","https://www.muji.com.kw/en/","https://www.muji.com.kw/en/search?q={query}","WEBVIEW",["home","fashion","books-office","beauty"]),
 page("lulu","LuLu Hypermarket","لولو هايبر ماركت","https://gcc.luluhypermarket.com/en-kw/","https://gcc.luluhypermarket.com/en-kw/list/?search_text={query}","HTML",["groceries","electronics","home","marketplaces","beauty"]),
 page("andalus","Andalus","الأندلس","https://andalus.com.kw/en/","https://andalus.com.kw/en/catalogsearch/result/?q={query}","HTML",["electronics","home"]),
 page("sssports","Sun & Sand Sports","صن آند ساند سبورتس","https://en-kw.sssports.com/","https://en-kw.sssports.com/search?q={query}","HTML",["sports","fashion"]),
 page("cityhyper","City Hypermarket","سيتي هايبر ماركت","https://www.cityhyper.com/","https://www.cityhyper.com/product-search/?q={query}","WEBVIEW",["groceries","home","electronics"]),
 page("taw9eel","Taw9eel","توصيل","https://www.taw9eel.com/en/","https://www.taw9eel.com/en/catalogsearch/result/?q={query}","HTML",["groceries","marketplaces","electronics","home"]),
 shopify("future","Future Store","فيوتشر","https://future.com.kw/",["phones","electronics"]),
 shopify("wibi","WiBi","وي بي","https://wibi.com.kw/",["electronics","phones","home"]),
 shopify("webstore","Web Store","ويب ستور","https://webstoreshops.com/",["phones","electronics"]),
 page("itcity","IT City","آي تي سيتي","https://itcityonlinestore.com/","https://itcityonlinestore.com/search?value={query}","WEBVIEW",["electronics","phones","gaming"]),
 page("cos","COS","كوس","https://kw.cos.com/en/","https://kw.cos.com/en/search?q={query}","WEBVIEW",["fashion"]),
 page("jarir","Jarir Bookstore","مكتبة جرير","https://www.jarir.com/kw-en/","https://www.jarir.com/kw-en/catalogsearch/result?search={query}","WEBVIEW",["books-office","electronics","phones","gaming"]),
 shopify("pinoyhyper","Pinoy Hyper","بينوي هايبر","https://pinoyhyper.com/",["groceries"]),
 page("sheeel","Sheeel","شيل","https://www.sheeel.com/en/","https://www.sheeel.com/en/catalogsearch/result/?q={query}","WEBVIEW",["marketplaces","home","beauty"]),
 page("geekay","Geekay","جيكاي","https://www.geekay.com/kuwait_en/","https://www.geekay.com/kuwait_en/catalogsearch/result/?q={query}","HTML",["gaming","electronics"]),
 dict(id="souqkw", nameEn="Souq Kuwait", nameAr="سوق الكويت", homepage="https://souq-kw.com/", group="LOCAL", method="API",
      categories=["home","marketplaces","electronics"],
      searchUrl="https://souq-kw.com/wp-json/wc/store/v1/products?search={query}&per_page=20",
      fields=dict(items="", name="name", price="prices.price", oldPrice="prices.regular_price", image="images.0.src",
                  link="permalink", inStock="is_in_stock", inStockTrue=["true"], priceScale=3)),
 shopify("makani","Makani Foods","مكاني فودز","https://makanifoods.com/",["groceries"]),
 page("drops","Drops","دروبس","https://drops.me/en-kw","https://drops.me/en-kw/s?q={query}","HTML",["groceries"]),
 page("sultan","The Sultan Center","مركز سلطان","https://www.sultan-center.com/","https://www.sultan-center.com/sultansearchs?q={query}","WEBVIEW",["groceries","home"]),
 page("grandhyper","Grand Hypermarket","جراند هايبر ماركت","https://kw.grandhyper.com/kw/en","https://kw.grandhyper.com/kw/en","LINK_ONLY",["groceries"]),
 page("ebaqala","eBaqala","إي بقالة","https://ebaqala.com/en/","https://ebaqala.com/en/search?s={query}","HTML",["groceries"]),
 shopify("gourmet","Gourmet Grocers","جورميه جروسرز","https://gourmet-grocers.com/",["groceries"]),
 page("gofresh","Go Fresh","جو فريش","https://gofresh.com.kw/shop.php","https://gofresh.com.kw/shop.php?q={query}","WEBVIEW",["groceries"]),
 page("coop","Co-op Kuwait","الجمعيات التعاونية","https://www.co-opkw.com/","https://www.co-opkw.com/","LINK_ONLY",["groceries"]),
 page("ninja","Ninja","نينجا","https://ananinja.com/kw/en","https://ananinja.com/kw/en/product/search?q={query}","HTML",["groceries","home","beauty"]),
 page("best","Best Al-Yousifi","بست اليوسفي","https://best.com.kw/en/","https://best.com.kw/en/search/{query}","WEBVIEW",["electronics","phones","home"]),
 page("ikea","IKEA","ايكيا","https://www.ikea.com/kw/en/","https://www.ikea.com/kw/en/search/?q={query}","WEBVIEW",["home"]),
 page("homecentre","Home Centre","هوم سنتر","https://www.homecentre.com/kw/en/","https://www.homecentre.com/kw/en/search?q={query}","HTML",["home"]),
 page("centrepoint","Centrepoint","سنتربوينت","https://www.centrepointstores.com/kw/en/","https://www.centrepointstores.com/kw/en/search?q={query}","HTML",["fashion","beauty","home"]),
 page("max","Max Fashion","ماكس","https://www.maxfashion.com/kw/en/","https://www.maxfashion.com/kw/en/search?q={query}","HTML",["fashion"]),
 page("sephora","Sephora","سيفورا","https://www.sephora.me/kw-en/","https://www.sephora.me/kw-en/search?q={query}","HTML",["beauty"]),
 page("namshi","Namshi","نمشي","https://www.namshi.com/kuwait-en/","https://www.namshi.com/kuwait-en/search?q={query}","HTML",["fashion","beauty","sports"],"INTERNATIONAL"),
 shopify("anker","Anker Kuwait","أنكر الكويت","https://ankerkuwait.com/",["electronics","phones"]),
 shopify("saifalnajmi","Saif Al Najmi","سيف النجمي","https://www.saifalnajmi.com/",["electronics","phones","gaming","home"]),
 shopify("techgoods","Tech Goods","تك جودز","https://techgoodskw.com/",["electronics","phones"]),
 shopify("astore","Astore","أستور","https://astorekw.com/",["electronics","phones","home","sports"]),
 shopify("quadra","Quadra Stores","كوادرا","https://quadrastores.com/",["gaming","electronics"]),
 page("alphastore","Alpha Store","ألفا ستور","https://www.alphastore.com.kw/","https://www.alphastore.com.kw/?s={query}&post_type=product","HTML",["phones","electronics"]),
 page("cavaraty","Cavaraty","كفراتي","https://www.cavaraty.com/","https://www.cavaraty.com/shop?search={query}","WEBVIEW",["phones","electronics"]),
 page("gentoo","Gentoo Shop","جنتو شوب","https://kw.gentooshop.com/ar","https://kw.gentooshop.com/search?q={query}","HTML",["phones","electronics","gaming"]),
# --- batch 2026-11-30 (held for v1.1)
 shopify("soooq","SOOOQ","سوق","https://soooq.com/",["home","marketplaces","phones"]),
 shopify("tashqila","Tashqila","تشكيلة","https://tashqila.com/",["phones","electronics","home"]),
 shopify("bobyangold","Bobyan Gold","بوبيان الذهبي","https://bobyangold.com/",["phones","electronics"]),
 shopify("colorwaves","Colorwaves","كلر ويفز","https://www.colorwaveskw.com/",["books-office","electronics"]),
 shopify("pczone","PC Zone","بي سي زون","https://pczonekw.com/",["gaming","electronics"]),
 shopify("amctech","AMC Tech","إي إم سي تك","https://amctechkwt.com/",["electronics","phones","gaming"]),
 shopify("newtech","NewTech","نيوتيك","https://newtechq8.com/",["electronics","phones"]),
 shopify("burhani","Burhani Car Accessories","برهاني لإكسسوارات السيارات","https://burhanicaracc.com/",["electronics"]),
 shopify("blando","Blando Store","بلاندو ستور","https://blandostore.com/",["home"]),
 shopify("tbark","Tbark Store","متجر تبارك","https://tbarkstore.com/",["home","beauty"]),
 page("gait","Gait","جيت","https://gait.com.kw/g_kw_ar/","https://gait.com.kw/g_kw_ar/catalogsearch/result/?q={query}","HTML",["phones","electronics"]),
 page("aawhome","AAW Home","إيه إيه دبليو هوم","https://aawhome.com/","https://aawhome.com/catalogsearch/result/?q={query}","HTML",["home","electronics"]),
 page("pixelhub","Pixel Hub","بكسل هب","https://pixelhubkw.com/en/","https://pixelhubkw.com/en/?s={query}&post_type=product","HTML",["gaming","electronics"]),
 page("deerah","Deerah Market","ديرة ماركت","https://deerahmarket.com/","https://deerahmarket.com/?s={query}&post_type=product","HTML",["home","electronics","sports"]),
 page("gamestore","GameStore","جيم ستور","https://www.gamestore.com.kw/","https://www.gamestore.com.kw/shop?search={query}","HTML",["gaming"]),
 page("kokonano","Kokonano","كوكونانو","https://kokonano.com/","https://kokonano.com/index.php?route=product/search&search={query}","HTML",["marketplaces","electronics","home"]),
 shopify("ashya2","Ashyaa","أشياء","https://www.ashya2stores.com/en",["marketplaces","home"]),
 page("noon","noon","نون","https://www.noon.com/kuwait-en/","https://www.noon.com/kuwait-en/search/?q={query}","WEBVIEW",["marketplaces","electronics","phones","fashion","beauty","home"],"INTERNATIONAL"),
 page("ubuy","Ubuy","يوباي","https://www.a.ubuy.com.kw/en/","https://www.a.ubuy.com.kw/en/search/?q={query}","WEBVIEW",["marketplaces","electronics"],"INTERNATIONAL"),
 page("gccgamers","GCC Gamers","جي سي سي جيمرز","https://gccgamers.com/kw","https://gccgamers.com/kw/search?q={query}","HTML",["gaming","electronics"],"INTERNATIONAL"),
 page("jomla","Jomla","متجر جملة","https://jomla.ae/ar/","https://jomla.ae/ar/shop/?query={query}","WEBVIEW",["electronics","phones","home"],"INTERNATIONAL"),
 page("amazon","Amazon","أمازون","https://www.amazon.com/","https://www.amazon.com/s?k={query}","LINK_ONLY",["marketplaces","electronics","books-office"],"INTERNATIONAL"),
 page("temu","Temu","تيمو","https://www.temu.com/","https://www.temu.com/search_result.html?search_key={query}","LINK_ONLY",["marketplaces","fashion","home"],"INTERNATIONAL"),
 page("aliexpress","AliExpress","علي إكسبريس","https://ar.aliexpress.com/","https://ar.aliexpress.com/w/wholesale-{query}.html","LINK_ONLY",["marketplaces","electronics","fashion","home"],"INTERNATIONAL"),
 page("alibaba","Alibaba","علي بابا","https://www.alibaba.com/","https://www.alibaba.com/trade/search?SearchText={query}","LINK_ONLY",["marketplaces"],"INTERNATIONAL"),
 page("shein","SHEIN","شي إن","https://ar.shein.com/","https://ar.shein.com/pdsearch/{query}/","LINK_ONLY",["fashion","beauty","home"],"INTERNATIONAL"),
]
for s in S: s.setdefault("logo", logo(s["homepage"]))
out = dict(version=1, categories=[dict(id=a,nameEn=b,nameAr=c,icon=d) for a,b,c,d in CATS], stores=S)
txt = json.dumps(out, ensure_ascii=False, indent=1)
open("recipes/stores.json","w").write(txt)
shutil.copy("recipes/stores.json","app/src/main/assets/stores.json")
print(len(S), "stores")
