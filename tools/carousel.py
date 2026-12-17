"""
Builds the carousel for the post «почитал перед сном — у питомца ужин» (1.24: the forms drawn anew).

    python tools/carousel.py        art/promo/carousel/01.png ... 06.png, 1080x1350 (4:5), and a contact sheet

Familiars are cut at full size from the forms sheets (art/forms/<species>.png, ancient row), the den from art/room.
"""
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont
from scipy import ndimage

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import familiars as fam  # noqa: E402

ROOT = fam.ROOT
OUT = os.path.join(ROOT, "art", "promo", "carousel")
RAW = os.path.join(ROOT, "reel", "raw")
FONTS = os.path.join(ROOT, "app", "src", "main", "res", "font")
W, H = 1080, 1350
BG_TOP, BG_BOT = (36, 28, 46), (22, 18, 30)
CREAM = (244, 232, 210)
MUTED = (176, 164, 190)
FORMS = [  # name, colour, genres
    ("Звёздная", (124, 138, 240), "фэнтези, фантастика"),
    ("Туманная", (150, 120, 200), "детективы, ужасы"),
    ("Цветущая", (232, 130, 168), "романы, поэзия"),
    ("Мудрая", (214, 172, 84), "классика, история,\nнон-фикшн"),
    ("Лесная", (110, 180, 104), "приключения\nи всё прочее"),
]


def font(name, size):
    return ImageFont.truetype(os.path.join(FONTS, name + ".ttf"), size)


def serif(size):
    return font("cormorant_bold", size)


def sans(size, w="semibold"):
    return font("nunito_" + w, size)


def canvas():
    g = np.linspace(0, 1, H)[:, None, None]
    a = np.array(BG_TOP)[None, None] * (1 - g) + np.array(BG_BOT)[None, None] * g
    im = Image.fromarray(np.repeat(a, W, axis=1).astype(np.uint8), "RGB").convert("RGBA")
    # A few faint specks of light, as in the den at night.
    rnd = np.random.default_rng(7)
    d = ImageDraw.Draw(im)
    for _ in range(46):
        x, y = rnd.integers(0, W), rnd.integers(0, H)
        r = rnd.choice([1, 1, 2])
        d.ellipse((x - r, y - r, x + r, y + r), fill=(255, 240, 210, int(rnd.integers(30, 90))))
    return im


def text(im, xy, s, f, fill=CREAM, anchor="ma", spacing=10):
    ImageDraw.Draw(im).multiline_text(xy, s, font=f, fill=fill, anchor=anchor, align="center", spacing=spacing)


def page_no(im, n, total=6):
    text(im, (W - 56, H - 64), f"{n}/{total}", sans(26), fill=(120, 110, 136), anchor="ra")


_cut = {}


def forms_of(sp):
    """The five ancient forms of a species, full size, transparent around."""
    if sp in _cut:
        return _cut[sp]
    im, solid = fam.load(os.path.join(ROOT, "art", "forms", sp + ".png"))
    prof = solid.sum(axis=1)
    h = len(prof)
    lo, hi = h * 3 // 10, h * 7 // 10
    cut = lo + int(np.argmin(prof[lo:hi]))
    band = solid[cut:].copy()
    out = []
    for s, e in fam.figures(band, count=5):
        m = band[:, s:e]
        lab, n = ndimage.label(m)
        if n > 1:
            sizes = ndimage.sum(m, lab, range(1, n + 1))
            m = np.isin(lab, [i + 1 for i, z in enumerate(sizes) if z >= sizes.max() * 0.05])
        ys = np.nonzero(m.any(axis=1))[0]
        xs = np.nonzero(m.any(axis=0))[0]
        part = im[cut:, s:e].copy()
        part[..., 3] = np.where(m, part[..., 3], 0)
        out.append(Image.fromarray(part[ys[0]:ys[-1] + 1, xs[0]:xs[-1] + 1], "RGBA"))
    _cut[sp] = out
    return out


def scale(img, size):
    """Resizes without the mush: going up, first by a whole factor with hard edges, then down with LANCZOS
    (premultiplied, so no dark fringe), and a light unsharp to bring back the drawn lines."""
    w, h = size
    if w <= img.width and h <= img.height:
        return img.convert("RGBa").resize(size, Image.LANCZOS).convert("RGBA")
    n = int(np.ceil(max(w / img.width, h / img.height))) + 1
    big = img.resize((img.width * n, img.height * n), Image.NEAREST)
    out = big.convert("RGBa").resize(size, Image.LANCZOS).convert("RGBA")
    return out.filter(ImageFilter.UnsharpMask(radius=1.2, percent=60, threshold=2))


def put(im, sprite, cx, bottom, height, shadow=True, max_w=None):
    """Pastes a familiar standing on `bottom`, centred on cx, scaled to `height` (and no wider than max_w)."""
    if max_w:
        height = min(height, max_w * sprite.height / sprite.width)
    k = height / sprite.height
    sp = scale(sprite, (max(1, round(sprite.width * k)), round(height)))
    x, y = round(cx - sp.width / 2), round(bottom - sp.height)
    if shadow:
        sh = Image.new("RGBA", im.size, (0, 0, 0, 0))
        ImageDraw.Draw(sh).ellipse((cx - sp.width * 0.38, bottom - 14, cx + sp.width * 0.38, bottom + 14),
                                   fill=(0, 0, 0, 110))
        im.alpha_composite(sh.filter(ImageFilter.GaussianBlur(8)))
    im.alpha_composite(sp, (x, y))
    return sp.width


def glow(im, cx, cy, r, color, alpha=70):
    g = Image.new("RGBA", im.size, (0, 0, 0, 0))
    ImageDraw.Draw(g).ellipse((cx - r, cy - r, cx + r, cy + r), fill=color + (alpha,))
    im.alpha_composite(g.filter(ImageFilter.GaussianBlur(r * 0.45)))


def screen(im, name, box, cx, top, width, radius=36):
    """A piece of a real screenshot as a rounded card with a soft shadow."""
    shot = Image.open(os.path.join(RAW, name)).convert("RGBA").crop(box)
    k = width / shot.width
    shot = scale(shot, (round(width), round(shot.height * k)))
    mask = Image.new("L", shot.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, shot.width - 1, shot.height - 1), radius, fill=255)
    x = round(cx - shot.width / 2)
    sh = Image.new("RGBA", im.size, (0, 0, 0, 0))
    ImageDraw.Draw(sh).rounded_rectangle((x - 4, top + 14, x + shot.width + 4, top + shot.height + 22), radius,
                                         fill=(0, 0, 0, 150))
    im.alpha_composite(sh.filter(ImageFilter.GaussianBlur(22)))
    im.paste(shot, (x, top), mask)
    ImageDraw.Draw(im).rounded_rectangle((x, top, x + shot.width - 1, top + shot.height - 1), radius,
                                         outline=(255, 255, 255, 40), width=2)
    return top + shot.height


def cutout(path):
    """A single drawn thing on magenta, trimmed."""
    im, solid = fam.load(path)
    ys = np.nonzero(solid.any(axis=1))[0]
    xs = np.nonzero(solid.any(axis=0))[0]
    return Image.fromarray(im[ys[0]:ys[-1] + 1, xs[0]:xs[-1] + 1], "RGBA")


def slide1():
    """The cover: the den at night, a familiar with a book, the post's first line."""
    room = Image.open(os.path.join(ROOT, "art", "room", "room_night.png")).convert("RGBA")
    k = H / room.height
    room = scale(room, (round(room.width * k), H))
    x = (room.width - W) // 2
    im = room.crop((x, 0, x + W, H))
    floor = 1150
    shelf = cutout(os.path.join(ROOT, "art", "room", "bookshelf.png"))
    put(im, shelf, 150, floor - 40, 640)
    candles = cutout(os.path.join(ROOT, "art", "room", "candles.png"))
    put(im, candles, 930, floor - 10, 200)
    glow(im, W // 2 + 60, floor - 260, 300, (255, 190, 110), 70)
    put(im, forms_of("kitsune")[3], W // 2 + 60, floor + 40, 560)
    # Dark at the top, for the words.
    g = np.clip(1 - np.linspace(0, 1, H) / 0.42, 0, 1) ** 1.4
    shade = np.zeros((H, W, 4), np.uint8)
    shade[..., :3] = BG_BOT
    shade[..., 3] = (g[:, None] * 245).astype(np.uint8)
    im.alpha_composite(Image.fromarray(shade, "RGBA"))
    bot = np.clip((np.linspace(0, 1, H) - 0.84) / 0.16, 0, 1)
    shade[..., 3] = (bot[:, None] * 200).astype(np.uint8)
    im.alpha_composite(Image.fromarray(shade, "RGBA"))
    text(im, (W // 2, 80), "почитал перед сном —\nу питомца ужин", serif(96), spacing=4)
    glow(im, 900, 610, 90, (120, 190, 255), 60)
    text(im, (900, 575), "+18 маны", serif(60), fill=(150, 205, 255))
    page_no(im, 1)
    return im


def slide2():
    """Growth: the egg, then the four stages."""
    im = canvas()
    text(im, (W // 2, 92), "отмечаешь страницы —\nон растёт", serif(88), spacing=4)
    text(im, (W // 2, 312), "дневник чтения, книги на полках\nи свой фамильяр", sans(38), fill=MUTED, spacing=8)
    sim, solid = fam.load(os.path.join(ROOT, "art", "familiars", "kitsune.png"))
    stages = []
    for s, e in fam.figures(solid, count=4):
        m = solid[:, s:e]
        lab, n = ndimage.label(m)
        sizes = ndimage.sum(m, lab, range(1, n + 1))
        m = lab == (int(np.argmax(sizes)) + 1)  # the body, not the floating flames
        ys = np.nonzero(m.any(axis=1))[0]
        xs = np.nonzero(m.any(axis=0))[0]
        part = sim[:, s:e].copy()
        part[..., 3] = np.where(m, part[..., 3], 0)
        stages.append(Image.fromarray(part[ys[0]:ys[-1] + 1, xs[0]:xs[-1] + 1], "RGBA"))
    egg = Image.open(os.path.join(ROOT, "app", "src", "main", "resources", "familiars", "egg_kitsune@2x.png"))
    egg = egg.crop(egg.getbbox())
    egg = egg.resize((egg.width * 3, egg.height * 3), Image.NEAREST)
    stages.append(forms_of("kitsune")[0])
    things = [egg, stages[0], stages[1], stages[2], stages[3]]
    heights = [190, 240, 310, 390, 480]
    labels = ["яйцо", "малыш", "подросток", "зрелость", "древность"]
    floor = 1060
    xs = [95, 255, 455, 690, 935]
    glow(im, 900, floor - 200, 220, FORMS[0][1], 60)
    for t, h, lab, cx in zip(things, heights, labels, xs):
        put(im, t, cx, floor, h, max_w=300)
        text(im, (cx, floor + 30), lab, sans(32), fill=MUTED)
    text(im, (W // 2, 1180), "а взрослый выбирает облик", serif(52))
    page_no(im, 2)
    return im


def slide3():
    im = canvas()
    text(im, (W // 2, 80), "облик зависит от книг", serif(88))
    text(im, (W // 2, 200), "чем кормишь, тем и станет", sans(38), fill=MUTED)
    sprites = forms_of("kitsune")
    rows = [(0, 1, 2), (3, 4)]
    for r, idx in enumerate(rows):
        bottom = 640 if r == 0 else 1110
        n = len(idx)
        for j, i in enumerate(idx):
            cx = W * (j + 0.5) / n if n == 3 else W * (j + 1) / 3
            name, col, genres = FORMS[i]
            glow(im, int(cx), bottom - 150, 150, col, 55)
            put(im, sprites[i], cx, bottom, 300)
            text(im, (cx, bottom + 22), name, serif(48), fill=col)
            text(im, (cx, bottom + 80), genres, sans(28), fill=MUTED, spacing=4)
    page_no(im, 3)
    return im


def slide4():
    im = canvas()
    text(im, (W // 2, 92), "после фэнтези надолго\nушёл в детективы", serif(84), spacing=4)
    a, b = forms_of("owlet")[0], forms_of("owlet")[1]
    glow(im, 270, 700, 220, FORMS[0][1], 60)
    glow(im, 810, 700, 220, FORMS[1][1], 60)
    put(im, a, 270, 900, 420)
    put(im, b, 810, 900, 420)
    # The arrow between them: dots, then a head.
    d = ImageDraw.Draw(im)
    for x in range(486, 586, 22):
        d.ellipse((x - 5, 700 - 5, x + 5, 700 + 5), fill=CREAM + (200,))
    d.polygon([(600, 682), (628, 700), (600, 718)], fill=CREAM)
    text(im, (270, 935), "Звёздная", serif(52), fill=FORMS[0][1])
    text(im, (810, 935), "Туманная", serif(52), fill=FORMS[1][1])
    text(im, (W // 2, 1080), "облик меняется не сразу —\nпостепенно, книга за книгой", sans(40), fill=MUTED, spacing=8)
    page_no(im, 4)
    return im


def slide5():
    im = canvas()
    text(im, (W // 2, 76), "35 питомцев × 5 обликов", serif(80))
    text(im, (W // 2, 182), "все нарисованы заново", sans(38), fill=MUTED)
    names = ["slime", "phoenix", "owlbear", "ghost", "snail", "raccoon", "sphinx"]
    y0, ch, cw = 250, (H - 250 - 50) / len(names), W / 5
    for r, sp in enumerate(names):
        bottom = y0 + ch * (r + 1) - 8
        for f, sprite in enumerate(forms_of(sp)):
            put(im, sprite, cw * (f + 0.5), bottom, ch - 14, shadow=False, max_w=cw - 20)
    page_no(im, 5)
    return im


def slide6():
    im = canvas()
    text(im, (W // 2, 330), "Familiar", serif(150))
    text(im, (W // 2, 510), "дневник чтения, где за книги\nкормишь фамильяра", sans(42), fill=MUTED, spacing=8)
    sprites = forms_of("dragon")
    for i, sp in enumerate(sprites):
        cx = W * (i + 0.5) / 5
        glow(im, int(cx), 840, 90, FORMS[i][1], 50)
        put(im, sp, cx, 950, 200, max_w=200)
    text(im, (W // 2, 1070), "а ваш бы в кого превратился?", serif(54))
    page_no(im, 6)
    return im


def main():
    os.makedirs(OUT, exist_ok=True)
    slides = [slide1(), slide2(), slide3(), slide4(), slide5(), slide6()]
    for i, s in enumerate(slides, 1):
        s.convert("RGB").save(os.path.join(OUT, f"{i:02d}.png"))
    sheet = Image.new("RGB", (W // 3 * len(slides) + 10 * (len(slides) - 1), H // 3), (0, 0, 0))
    for i, s in enumerate(slides):
        sheet.paste(s.convert("RGB").resize((W // 3, H // 3), Image.LANCZOS), (i * (W // 3 + 10), 0))
    sheet.save(os.path.join(OUT, "sheet.png"))
    print("wrote", len(slides), "slides to", OUT)


if __name__ == "__main__":
    main()
