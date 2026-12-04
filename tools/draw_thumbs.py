"""Draws the sample product pictures used by the screenshot test (app/src/test/resources/thumbs)."""
from PIL import Image, ImageDraw, ImageFilter
import os
OUT = "app/src/test/resources/thumbs"
S = 400

def canvas(bg=(246, 247, 249)):
    im = Image.new("RGB", (S * 2, S * 2), bg)
    return im, ImageDraw.Draw(im)

def shadow(im, box, r=40, a=70):
    sh = Image.new("L", im.size, 0)
    ImageDraw.Draw(sh).rounded_rectangle(box, r, fill=a)
    sh = sh.filter(ImageFilter.GaussianBlur(30))
    im.paste((150, 155, 165), (0, 0), sh)

def bud(d, cx, cy, body, tip, flip=1, k=1.0):
    d.ellipse([cx - 70 * k, cy - 80 * k, cx + 70 * k, cy + 60 * k], fill=body)
    d.ellipse([cx - 45 * k + 40 * flip * k, cy - 55 * k, cx + 25 * k + 40 * flip * k, cy + 15 * k], fill=tip)
    d.rounded_rectangle([cx - 22 * k, cy + 20 * k, cx + 22 * k, cy + 230 * k], 22 * k, fill=body)
    d.ellipse([cx - 14 * k, cy + 200 * k, cx + 14 * k, cy + 228 * k], fill=tip)

def case(d, box, body, line, open_=False):
    x0, y0, x1, y1 = box
    d.rounded_rectangle(box, 120, fill=body)
    mid = y0 + (y1 - y0) * 0.38
    d.line([x0 + 20, mid, x1 - 20, mid], fill=line, width=6)
    d.ellipse([(x0 + x1) / 2 - 12, mid + 40, (x0 + x1) / 2 + 12, mid + 64], fill=(120, 200, 140))

def save(im, name):
    im.resize((S, S), Image.LANCZOS).save(os.path.join(OUT, name), quality=92)

# 1 white earbuds + case
im, d = canvas(); shadow(im, [170, 470, 630, 720])
case(d, [180, 380, 560, 700], (252, 252, 252), (215, 218, 224))
d.rounded_rectangle([180, 380, 560, 700], 120, outline=(220, 223, 228), width=4)
bud(d, 560, 260, (250, 250, 250), (200, 204, 212), -1); d.ellipse([490, 180, 630, 320], outline=(222, 225, 230), width=3)
save(im, "earbuds_white.jpg")
# 2 black earbuds
im, d = canvas(); shadow(im, [160, 500, 640, 740])
case(d, [170, 420, 630, 720], (38, 40, 46), (70, 74, 82))
bud(d, 300, 210, (30, 32, 38), (90, 94, 104), 1, 0.9); bud(d, 520, 210, (30, 32, 38), (90, 94, 104), -1, 0.9)
save(im, "earbuds_black.jpg")
# 3 sport earbuds with hooks (blue)
im, d = canvas(); shadow(im, [200, 560, 600, 740])
for cx, fl in ((290, 1), (510, -1)):
    d.arc([cx - 130, 130, cx + 130, 450], 150 if fl == 1 else -150, 30 if fl == 1 else 210, fill=(40, 110, 220), width=34)
    d.ellipse([cx - 80, 330, cx + 80, 490], fill=(30, 95, 205)); d.ellipse([cx - 40, 370, cx + 40, 450], fill=(160, 200, 255))
d.rounded_rectangle([250, 560, 550, 700], 60, fill=(35, 40, 52))
save(im, "earbuds_sport.jpg")
# 4 over-ear headphones (beige)
im, d = canvas(); shadow(im, [170, 560, 630, 740])
d.arc([170, 110, 630, 600], 180, 360, fill=(205, 190, 168), width=50)
for x in (150, 520):
    d.rounded_rectangle([x, 330, x + 130, 640], 60, fill=(222, 208, 186)); d.rounded_rectangle([x + 30, 370, x + 100, 600], 35, fill=(150, 135, 115))
save(im, "headphones.jpg")
# 5 kids earbuds pink / open case
im, d = canvas(); shadow(im, [190, 520, 610, 740])
d.rounded_rectangle([200, 430, 600, 710], 110, fill=(250, 170, 196)); d.rounded_rectangle([230, 460, 570, 560], 50, fill=(232, 130, 165))
bud(d, 330, 300, (255, 190, 210), (220, 120, 155), 1, 0.7); bud(d, 470, 300, (255, 190, 210), (220, 120, 155), -1, 0.7)
save(im, "earbuds_pink.jpg")
# 6 earbuds case alone, matte grey
im, d = canvas((240, 242, 245)); shadow(im, [200, 470, 600, 720])
case(d, [210, 280, 590, 690], (130, 136, 146), (100, 105, 114))
save(im, "earbuds_grey.jpg")
print(sorted(os.listdir(OUT)))
