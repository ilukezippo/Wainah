"""Puts the rendered screens (app/build/store/*.png) in a phone frame and builds the README banner.

Run after: WAINAH_SHOTS=1 gradle :app:testDebugUnitTest --tests "*StoreShots*"
Writes shots/<name>.png (540x1125), shots/combo.png (1600x980) and docs/img/<name>.webp for the website.
"""
import os
import sys
from PIL import Image, ImageDraw, ImageFilter

SRC, SHOTS, WEB = "app/build/store", "shots", "docs/img"
W, H, BEZEL, R_OUT, R_IN = 540, 1125, 21, 56, 40
COMBO = ("stores", "results", "grouped")          # left, middle (raised), right


def rounded_mask(size, r):
    m = Image.new("L", (size[0] * 4, size[1] * 4), 0)
    ImageDraw.Draw(m).rounded_rectangle([0, 0, size[0] * 4 - 1, size[1] * 4 - 1], r * 4, fill=255)
    return m.resize(size, Image.LANCZOS)


def frame(screen: Image.Image) -> Image.Image:
    out = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    body = Image.new("RGBA", (W, H))
    d = ImageDraw.Draw(body)
    d.rounded_rectangle([0, 0, W - 1, H - 1], R_OUT, fill=(19, 21, 21))                     # outer edge
    d.rounded_rectangle([1, 1, W - 2, H - 2], R_OUT - 1, fill=(50, 60, 57))                # rim highlight
    d.rounded_rectangle([3, 3, W - 4, H - 4], R_OUT - 3, fill=(22, 28, 26))                # bezel
    d.rounded_rectangle([15, 15, W - 16, H - 16], R_OUT - 12, fill=(14, 19, 18))           # inner ring
    out.paste(body, (0, 0), rounded_mask((W, H), R_OUT))
    sw, sh = W - 2 * BEZEL, H - 2 * BEZEL
    scr = screen.convert("RGB").resize((sw, sh), Image.LANCZOS)
    out.paste(scr, (BEZEL, BEZEL), rounded_mask((sw, sh), R_IN))
    ImageDraw.Draw(out).ellipse([W // 2 - 7, BEZEL + 8, W // 2 + 7, BEZEL + 22], fill=(8, 10, 10))   # camera
    return out


def gradient(w, h):
    stops = [(0.0, (8, 52, 44)), (0.5, (14, 110, 92)), (1.0, (150, 112, 28))]     # deep teal -> teal -> amber
    g = Image.new("RGB", (w, h))
    px = g.load()
    for y in range(h):
        for x in range(w):
            t = (x / w * 0.75 + y / h * 0.25)
            for (a, ca), (b, cb) in zip(stops, stops[1:]):
                if a <= t <= b:
                    k = (t - a) / (b - a)
                    px[x, y] = tuple(int(ca[i] + (cb[i] - ca[i]) * k) for i in range(3))
                    break
    vignette = Image.new("L", (w, h), 0)
    ImageDraw.Draw(vignette).ellipse([-w * 0.2, -h * 0.4, w * 1.2, h * 1.3], fill=255)
    dark = Image.new("RGB", (w, h), (6, 20, 17))
    return Image.composite(g, dark, vignette.filter(ImageFilter.GaussianBlur(160)))


def combo(phones):
    cw, ch, pw = 1600, 980, 430
    out = gradient(cw, ch).convert("RGBA")
    ph = round(H * pw / W)
    for i, (img, x, y) in enumerate(zip(phones, (150, 585, 1020), (110, 60, 110))):
        p = img.resize((pw, ph), Image.LANCZOS)
        shadow = Image.new("RGBA", (cw, ch), (0, 0, 0, 0))
        ImageDraw.Draw(shadow).rounded_rectangle([x + 10, y + 30, x + pw - 10, y + ph + 30], 50, fill=(0, 0, 0, 120))
        out = Image.alpha_composite(out, shadow.filter(ImageFilter.GaussianBlur(28)))
        out.alpha_composite(p, (x, y))
    return out.convert("RGB")


def main():
    names = sorted(f[:-4] for f in os.listdir(SRC) if f.endswith(".png"))
    if not names:
        sys.exit(f"No screens in {SRC}: run the StoreShots test first.")
    os.makedirs(SHOTS, exist_ok=True); os.makedirs(WEB, exist_ok=True)
    framed = {}
    for n in names:
        framed[n] = frame(Image.open(os.path.join(SRC, n + ".png")))
        framed[n].save(os.path.join(SHOTS, n + ".png"), optimize=True)
        framed[n].save(os.path.join(WEB, n + ".webp"), quality=88, method=6)
    if all(n in framed for n in COMBO):
        c = combo([framed[n] for n in COMBO])
        c.save(os.path.join(SHOTS, "combo.png"), optimize=True)
        c.save(os.path.join(WEB, "combo.webp"), quality=86, method=6)
    print("framed:", ", ".join(names))


if __name__ == "__main__":
    main()
