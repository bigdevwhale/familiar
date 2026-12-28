"""
Cuts the drawn familiar sheets (art/familiars/<species>.png, four stages in a row) into 80x80 sprites
for the app, and finds where each sprite's eyes are so the app can blink and close them.

    python tools/familiars.py

Writes app/src/main/resources/familiars/<species>_<stage>.png (and a twice finer <species>_<stage>@2x.png), faces.txt next to them, and a debug
sheet with the eyes boxed to app/build/art/familiars.png.
"""
import os
import sys

import numpy as np
from PIL import Image
from scipy import ndimage

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "art", "familiars")
OUT = os.path.join(ROOT, "app", "src", "main", "resources", "familiars")
DEBUG = os.path.join(ROOT, "app", "build", "art", "familiars.png")

SPECIES = ["mimic", "kitsune", "slime", "dragon", "phoenix", "griffin", "owlbear", "moth",
           "tanuki", "sprout", "ghost", "wyrm", "chimera", "magpie",
           "hydra", "bayun", "snail", "salamander", "automaton", "pixie", "raven", "sphinx", "owlet",
           "wisp", "lovebirds", "ferret", "kraken", "hare", "sloth",
           "toad", "mouse", "raccoon", "myna", "yeti", "tortoise",
           "chameleon", "spider", "bumblebee", "bowerbird", "werewolf", "bat", "jumper"]
STAGES = ["baby", "young", "adult", "ancient"]
SIZE = 80
GROUND = 77          # the bottom row a familiar stands on
MAX_W, MAX_H = 78, 76

# Eyes the finder gets wrong, by hand: (x0, y0, x1, y1) of each eye in sprite pixels.
EYES = {
    "owlet_baby": [(32, 51, 38, 57), (43, 51, 49, 57)],
    # The twelve of 2026-11-30.
    "toad_ancient": [(24, 20, 31, 29), (49, 20, 57, 29)],
    "mouse_adult": [(29, 42, 36, 49), (42, 42, 49, 49)],
    "mouse_ancient": [(20, 30, 28, 39), (37, 30, 44, 39)],
    "wisp_ancient": [(29, 48, 35, 55), (44, 48, 50, 55)],
    "kraken_adult": [(29, 40, 35, 48), (42, 40, 48, 48)],
    "myna_young": [(29, 38, 36, 45), (44, 38, 50, 45)],
    "myna_adult": [(25, 26, 33, 35), (44, 26, 51, 35)],
    # Two birds, four eyes: the left bird's pair first.
    "lovebirds_baby": [(28, 50, 32, 55), (36, 50, 40, 55), (43, 50, 47, 55), (50, 50, 54, 55)],
    "lovebirds_young": [(25, 45, 30, 50), (34, 45, 39, 50), (40, 45, 45, 50), (50, 45, 55, 50)],
    "lovebirds_adult": [(22, 39, 27, 45), (33, 39, 38, 45), (40, 39, 45, 45), (51, 39, 56, 45)],
    "lovebirds_ancient": [(21, 23, 28, 30), (33, 23, 40, 30), (40, 23, 46, 30), (53, 23, 59, 30)],
    "sloth_baby": [(31, 52, 36, 57), (44, 52, 48, 57)],
    "sloth_young": [(30, 46, 35, 51), (44, 46, 49, 51)],
    "sloth_adult": [(30, 30, 35, 35), (45, 30, 50, 35)],
    "sloth_ancient": [(27, 25, 33, 32), (46, 25, 52, 32)],
    "toad_baby": [(30, 51, 35, 56), (43, 51, 49, 56)],
    "ferret_baby": [(31, 50, 36, 55), (40, 50, 46, 55)],
    "mouse_baby": [(33, 54, 38, 59), (41, 54, 46, 59)],
    "owlet_young": [(31, 43, 37, 49), (43, 43, 50, 49)],
    "owlet_adult": [(30, 34, 37, 42), (44, 34, 51, 42)],
    "owlet_ancient": [(28, 25, 37, 34), (45, 25, 54, 34)],
    "pixie_ancient": [(29, 22, 37, 29), (42, 22, 50, 29)],
    "slime_baby": [(30, 58, 37, 65), (43, 58, 50, 65)],
    "slime_young": [(28, 50, 36, 58), (44, 50, 53, 58)],
    "slime_adult": [(24, 42, 36, 54), (46, 42, 57, 54)],
    "slime_ancient": [(20, 35, 34, 48), (46, 35, 60, 48)],
    # Separate the eyes from the dark nose and the line of the muzzle.
    "kitsune_baby": [(31, 56, 38, 62), (41, 56, 48, 62)],
    "kitsune_young": [(31, 49, 38, 56), (42, 49, 49, 56)],
    "kitsune_adult": [(30, 42, 37, 49), (42, 42, 49, 49)],
    "kitsune_ancient": [(29, 35, 37, 43), (43, 35, 51, 43)],
    "kitsune_adult_astral": [(30, 44, 37, 51), (43, 44, 50, 51)],
    "kitsune_adult_shadow": [(28, 44, 35, 51), (40, 44, 47, 51)],
    "kitsune_adult_bloom": [(30, 44, 38, 52), (43, 44, 51, 52)],
    "kitsune_adult_sage": [(29, 45, 36, 52), (42, 45, 49, 52)],
    "kitsune_adult_wild": [(30, 44, 37, 51), (43, 44, 50, 51)],
    "kitsune_ancient_astral": [(28, 28, 37, 36), (43, 28, 52, 36)],
    "kitsune_ancient_shadow": [(27, 28, 36, 36), (42, 28, 51, 36)],
    "kitsune_ancient_bloom": [(28, 28, 37, 36), (44, 28, 53, 36)],
    "kitsune_ancient_sage": [(29, 28, 37, 36), (43, 28, 51, 36)],
    "kitsune_ancient_wild": [(28, 28, 37, 36), (43, 28, 52, 36)],
    "moth_young": [(32, 53, 37, 58), (42, 53, 47, 58)],
    "sprout_ancient": [(28, 41, 37, 50), (45, 41, 53, 50)],
    "chimera_adult": [(30, 34, 37, 41), (43, 34, 50, 41)],
    "magpie_baby": [(29, 46, 36, 51), (39, 46, 45, 51)],
    "magpie_young": [(27, 38, 33, 44), (37, 38, 43, 44)],
    "magpie_adult": [(21, 28, 28, 35), (33, 28, 40, 35)],
    "magpie_ancient": [(19, 21, 27, 28), (33, 21, 41, 28)],
}


def lum(a):
    return (0.3 * a[..., 0] + 0.59 * a[..., 1] + 0.11 * a[..., 2]) / 255.0


def unchecker(rgb):
    """Some sheets came with the transparency checkerboard painted in. Takes it out: the part joined to
    the edge, and any closed-in patch of it (between a tail and a body)."""
    h, w, _ = rgb.shape
    mn = rgb.min(axis=2).astype(int)
    mx = rgb.max(axis=2).astype(int)
    grey = (mn >= 115) & (mx - mn <= 26)
    border = np.concatenate([rgb[0], rgb[-1], rgb[:, 0], rgb[:, -1]]).astype(int)
    q = (border // 8) * 8
    vals, counts = np.unique(q[:, 0] * 65536 + q[:, 1] * 256 + q[:, 2], return_counts=True)
    top = vals[np.argsort(-counts)][:2]
    tones = [np.array([t // 65536, (t // 256) % 256, t % 256]) + 4 for t in top]
    near = [np.abs(rgb.astype(int) - t).max(axis=2) <= 22 for t in tones]
    lab, n = ndimage.label(grey)
    gone = np.zeros((h, w), bool)
    edge = set(np.unique(np.concatenate([lab[0], lab[-1], lab[:, 0], lab[:, -1]]))) - {0}
    for i, sl in enumerate(ndimage.find_objects(lab), start=1):
        m = lab[sl] == i
        if i in edge:
            gone[sl] |= m
            continue
        area = m.sum()
        if area < 80:
            continue
        f0 = (near[0][sl] & m).sum() / area
        f1 = (near[1][sl] & m).sum() / area
        if f0 >= 0.15 and f1 >= 0.15:
            gone[sl] |= m
    return ~gone


def keyed(rgb):
    """Pixels of the flat magenta (#FF00FF) the sheets are drawn on, with the blend into it at the edges."""
    c = rgb.astype(int)
    # Plainly the key colour, and the blend next to it; violet fur and pink blush further in stay.
    strict = (c[..., 0] > 190) & (c[..., 2] > 190) & (c[..., 1] < 100)
    blend = np.minimum(c[..., 0], c[..., 2]) - c[..., 1] > 70
    return strict | (blend & ndimage.binary_dilation(strict, iterations=2))


def load(path):
    im = np.array(Image.open(path).convert("RGBA"))
    a = im[..., 3]
    border = np.concatenate([im[0, :, :3], im[-1, :, :3], im[:, 0, :3], im[:, -1, :3]])
    if (a == 0).mean() <= 0.05 and keyed(border[None])[0].mean() > 0.8:
        solid = ~ndimage.binary_dilation(keyed(im[..., :3]), iterations=1)
        im[..., 3] = np.where(solid, 255, 0)
    elif (a == 0).mean() > 0.05:
        solid = a >= 128
    else:
        solid = unchecker(im[..., :3])
        im[..., 3] = np.where(solid, 255, 0)
    # Specks left over from the background.
    lab, n = ndimage.label(solid)
    sizes = ndimage.sum(solid, lab, range(1, n + 1))
    for i, s in enumerate(sizes, start=1):
        if s < 120:
            solid[lab == i] = False
    im[..., 3] = np.where(solid, im[..., 3], 0)
    return im, solid


def figures(solid, count=4):
    """Column ranges of the figures, left to right. Touching neighbours are split at the thinnest column."""
    prof = solid.sum(axis=0)
    on = prof > 0
    runs = []
    x = 0
    while x < len(on):
        if on[x]:
            s = x
            while x < len(on) and on[x]:
                x += 1
            runs.append([s, x])
        else:
            x += 1
    while len(runs) > count:
        gaps = [runs[i + 1][0] - runs[i][1] for i in range(len(runs) - 1)]
        i = int(np.argmin(gaps))
        runs[i][1] = runs[i + 1][1]
        del runs[i + 1]
    while len(runs) < count:
        i = max(range(len(runs)), key=lambda k: runs[k][1] - runs[k][0])
        s, e = runs[i]
        lo, hi = s + (e - s) // 5, e - (e - s) // 5
        cut = lo + int(np.argmin(prof[lo:hi]))
        runs[i:i + 1] = [[s, cut], [cut, e]]
    return runs


def find_eyes(img, solid, shine=225, ring_dark=0.55, dark_l=0.32):
    """Each eye is a dark bead with a white shine in it. Returns two boxes (x0, y0, x1, y1) or None."""
    rgb = img[..., :3].astype(int)
    L = lum(rgb)
    area = solid.sum()
    white = solid & (rgb.min(axis=2) >= shine)
    dark = solid & (L < dark_l)
    lab, n = ndimage.label(white)
    cands = []
    for i, sl in enumerate(ndimage.find_objects(lab), start=1):
        m = lab == i
        a = m.sum()
        if not (area * 0.0002 <= a <= area * 0.012):
            continue
        r = max(3, int(np.sqrt(a)))
        ring = ndimage.binary_dilation(m, iterations=r) & ~m
        if dark[ring].mean() < ring_dark:
            continue
        cy, cx = ndimage.center_of_mass(m)
        # The bead: dark pixels joined to the shine, kept to a window around it.
        half = int(np.sqrt(a) * 2.6) + 4
        y0, y1 = max(0, int(cy) - half), min(img.shape[0], int(cy) + half)
        x0, x1 = max(0, int(cx) - half), min(img.shape[1], int(cx) + half)
        win = (dark | m)[y0:y1, x0:x1]
        wl, _ = ndimage.label(win)
        ids = set(np.unique(wl[(m[y0:y1, x0:x1])])) - {0}
        bead = np.isin(wl, list(ids))
        # Kept to a round eye's reach from the shine, so dark wood or feathers around it don't count.
        yy, xx = np.mgrid[y0:y1, x0:x1]
        bead &= (yy - cy) ** 2 + (xx - cx) ** 2 <= (np.sqrt(a) * 2.4) ** 2
        ys, xs = np.nonzero(bead)
        cands.append((a, cx, cy, (x0 + xs.min(), y0 + ys.min(), x0 + xs.max() + 1, y0 + ys.max() + 1)))
    best = None
    for i in range(len(cands)):
        for j in range(i + 1, len(cands)):
            a, b = cands[i], cands[j]
            size = np.sqrt(max(a[0], b[0]))
            if max(a[0], b[0]) / min(a[0], b[0]) > 2.6 or abs(a[2] - b[2]) > size * 1.6 or abs(a[1] - b[1]) < size * 2.5:
                continue
            score = a[0] + b[0]
            if best is None or score > best[0]:
                best = (score, sorted([a, b], key=lambda c: c[1]))
    return None if best is None else [c[3] for c in best[1]]


def crisp(part, w, h, colors=64):
    """Shrinks a drawn figure to w x h without blending: the figure is first brought down to a small
    palette, then each sprite pixel takes the commonest palette colour in its block of the drawing.
    Averaging instead (a box filter) mixes neighbours into muddy in-between tones and soft edges."""
    ph, pw = part.shape[:2]
    opaque = part[..., 3] >= 128
    rgb = Image.fromarray(part[..., :3], "RGB")
    pal = rgb.quantize(colors=colors, method=Image.Quantize.MEDIANCUT, dither=Image.Dither.NONE)
    idx = np.array(pal)
    palette = np.array(pal.getpalette()[:colors * 3], np.uint8).reshape(-1, 3)
    out = np.zeros((h, w, 4), np.uint8)
    xs = np.linspace(0, pw, w + 1).astype(int)
    ys = np.linspace(0, ph, h + 1).astype(int)
    for j in range(h):
        for i in range(w):
            ys0, ys1, xs0, xs1 = ys[j], max(ys[j + 1], ys[j] + 1), xs[i], max(xs[i + 1], xs[i] + 1)
            o = opaque[ys0:ys1, xs0:xs1]
            if o.mean() < 0.45:
                continue
            # The middle of the block counts double, so thin lines keep to their place.
            block = idx[ys0:ys1, xs0:xs1]
            cy0, cy1 = (ys1 - ys0) // 4, ys1 - ys0 - (ys1 - ys0) // 4
            cx0, cx1 = (xs1 - xs0) // 4, xs1 - xs0 - (xs1 - xs0) // 4
            counts = np.bincount(block[o], minlength=colors).astype(float)
            inner = block[cy0:cy1, cx0:cx1][o[cy0:cy1, cx0:cx1]]
            if inner.size:
                counts += np.bincount(inner, minlength=colors)
            out[j, i, :3] = palette[int(np.argmax(counts))]
            out[j, i, 3] = 255
    return out


def outline(sprite):
    """An even dark edge: every pixel touching the outside is darkened, so a figure the drawing
    lined thinly or in its own colour (the slime's green) still has a firm line like the rest."""
    a = sprite[..., 3] > 0
    # Small loose bits (sparks, floating flames) keep their glow.
    lab, n = ndimage.label(a)
    sizes = ndimage.sum(a, lab, range(1, n + 1))
    body = np.isin(lab, [i + 1 for i, v in enumerate(sizes) if v >= 40])
    edge = body & ndimage.binary_dilation(~a, iterations=1)
    rgb = sprite[..., :3].astype(float)
    L = lum(rgb)
    ink = np.array([22.0, 14.0, 26.0])
    for y, x in zip(*np.nonzero(edge)):
        if L[y, x] > 0.16:
            sprite[y, x, :3] = (rgb[y, x] * 0.18 + ink * 0.82).astype(np.uint8)
    return sprite


def copy_eye(sprite, src, dst):
    """Mends an eye that came out ragged at a small size from its twin: the dark of the eye and its shine
    are copied from box [src] onto box [dst] (same size), over the patch the eye sits in."""
    rgb = sprite[..., :3].astype(int)
    L = lum(rgb)
    sat = (rgb.max(axis=2) - rgb.min(axis=2)) / np.maximum(rgb.max(axis=2), 1)
    core = lambda y, x: L[y, x] < 0.14 or (L[y, x] > 0.85 and sat[y, x] < 0.15)
    clear = lambda y, x: L[y, x] < 0.3 or (L[y, x] > 0.85 and sat[y, x] < 0.15)
    sx0, sy0, sx1, sy1 = src
    dx0, dy0 = dst[0], dst[1]
    patch = [tuple(rgb[y, x]) for y in range(dy0, dy0 + sy1 - sy0) for x in range(dx0, dx0 + sx1 - sx0) if 0.14 <= L[y, x] < 0.35]
    fill = max(set(patch), key=patch.count) if patch else (60, 38, 30)
    for y in range(sy1 - sy0):
        for x in range(sx1 - sx0):
            ty, tx = dy0 + y, dx0 + x
            if clear(ty, tx):
                sprite[ty, tx, :3] = fill
    for y in range(sy1 - sy0):
        for x in range(sx1 - sx0):
            if core(sy0 + y, sx0 + x):
                sprite[dy0 + y, dx0 + x, :3] = sprite[sy0 + y, sx0 + x, :3]
    return sprite


# Small sprites whose eyes came out uneven, mended from the better one: (from box, to box).
MEND = {
    # The sloth's right eye came out a crescent at 80 pixels, like a wink (the user saw it half shut).
    "sloth_ancient": ((27, 25, 33, 32), (46, 25, 52, 32)),
    "sloth_adult": ((30, 30, 35, 35), (45, 30, 50, 35)),
}


def eye_mask(sprite, box, glasses=False, core=False):
    """The exact pixels of one eye in an 80x80 sprite: what differs from the skin around it, joined to
    the middle of the marked box. The app paints over just these when the eye closes."""
    rgb = sprite[..., :3].astype(int)
    a = sprite[..., 3] > 0
    L = lum(rgb)
    x0, y0, x1, y1 = box
    # The skin: the commonest colour right around the box, outline aside (the tanuki's dark mask counts as skin).
    ring = []
    for y in range(max(0, y0 - 2), min(SIZE, y1 + 2)):
        for x in range(max(0, x0 - 2), min(SIZE, x1 + 2)):
            if x0 <= x < x1 and y0 <= y < y1:
                continue
            if a[y, x] and L[y, x] >= 0.13:
                ring.append(tuple((rgb[y, x] // 16) * 16))
    if ring:
        vals, counts = np.unique(np.array(ring), axis=0, return_counts=True)
        skin = vals[np.argmax(counts)] + 8
    else:
        skin = np.array([200, 160, 120])
    sl = (0.3 * skin[0] + 0.59 * skin[1] + 0.11 * skin[2]) / 255
    dist = np.abs(rgb - skin).sum(axis=2)
    mx, mn = rgb.max(axis=2), rgb.min(axis=2)
    sat = np.where(mx > 0, (mx - mn) / np.maximum(mx, 1), 0)
    # Blush, not orange fur: as much blue as green.
    pink = (rgb[..., 0] - rgb[..., 1] > 50) & (rgb[..., 0] > 170) & (rgb[..., 2] >= rgb[..., 1] - 12)
    # The sprite's own outline: dark pixels touching the outside.
    outside = ~a
    edge = a & ndimage.binary_dilation(outside, iterations=1)
    m = np.zeros((SIZE, SIZE), bool)
    for y in range(max(0, y0 - 2), min(SIZE, y1 + 2)):
        for x in range(max(0, x0 - 2), min(SIZE, x1 + 2)):
            if not a[y, x] or pink[y, x] or edge[y, x]:
                continue
            # Gold spectacle rims stay on when the eyes close.
            r, g, b = rgb[y, x]
            if glasses and r > 140 and g > 90 and b < 110 and r - b > 70:
                continue
            inside = x0 <= x < x1 and y0 <= y < y1
            if core:
                # Eyes set in a dark patch (the tanuki's mask): only the black of the eye and its shine go.
                if inside and (L[y, x] < 0.2 or (L[y, x] > 0.8 and sat[y, x] < 0.15)):
                    m[y, x] = True
                continue
            darker = L[y, x] < sl - 0.15
            grey = sat[y, x] < 0.14 and dist[y, x] > 70
            if (inside and dist[y, x] > 60) or darker or grey:
                m[y, x] = True
    # In a dark patch every bit of the eye inside its box goes, joined to the middle or not.
    if core and m.any():
        return ndimage.binary_fill_holes(m)
    # Keep what joins the middle of the box.
    lab, n = ndimage.label(m, structure=np.ones((3, 3)))
    core = lab[y0 + (y1 - y0) // 4:y1 - (y1 - y0) // 4, x0 + (x1 - x0) // 4:x1 - (x1 - x0) // 4]
    ids = [i for i in np.unique(core) if i]
    if not ids:
        return None
    m = np.isin(lab, ids)
    # No further than a round eye inside its box reaches: darker fur, a mane or a wing joined to the eye stays put.
    yy, xx = np.mgrid[0:SIZE, 0:SIZE]
    cx, cy = (x0 + x1 - 1) / 2, (y0 + y1 - 1) / 2
    rx, ry = (x1 - x0) / 2 + 0.8, (y1 - y0) / 2 + 0.8
    m &= ((xx - cx) / rx) ** 2 + ((yy - cy) / ry) ** 2 <= 1
    # The drawn eye's own outline and lashes reach a little past that: dark or grey pixels joined to the eye
    # within a pixel or two more go as well, or they'd stay behind as stray marks beside the closed lid.
    reach = ((xx - cx) / (rx + 1.2)) ** 2 + ((yy - cy) / (ry + 1.0)) ** 2 <= 1
    stray = a & ~pink & ~edge & reach & ((L < sl - 0.15) | ((sat < 0.14) & (dist > 70)))
    if glasses:
        gold = (rgb[..., 0] > 140) & (rgb[..., 1] > 90) & (rgb[..., 2] < 110) & (rgb[..., 0] - rgb[..., 2] > 70)
        stray &= ~gold
    # One pixel only, and not onto a line that runs on past it (the moth's head, the chimera's fur and nose):
    # a pixel goes only if no dark pixel continues beyond it outside the reach.
    grow = ndimage.binary_dilation(m, structure=np.ones((3, 3))) & stray & ~m
    darkish = a & (L < sl - 0.15)
    beyond = darkish & ~reach & ~m
    grow &= ~ndimage.binary_dilation(beyond, structure=np.ones((3, 3)))
    m |= grow
    # The edge of a coloured iris (the sprout's green) can sit just past the box: bright pixels joined to the
    # eye whose hue is plainly not the skin's go too. Pale fur (the kitsune's cream muzzle) and blush stay.
    import colorsys
    sh = colorsys.rgb_to_hsv(*(skin / 255.0))[0]
    near = ndimage.binary_dilation(m, iterations=2) & ~m & a & ~pink & ~edge
    near &= ((xx - cx) / (rx + 1.5)) ** 2 + ((yy - cy) / (ry + 1.5)) ** 2 <= 1
    for y, x in zip(*np.nonzero(near)):
        if sat[y, x] < 0.4 or L[y, x] < 0.2:
            continue
        h = colorsys.rgb_to_hsv(*(rgb[y, x] / 255.0))[0]
        if min(abs(h - sh), 1 - abs(h - sh)) > 0.06:
            m[y, x] = True
    if sl < 0.3:
        # On a dark face (the magpie) the eye's own light rim and shine sit right at its edge: they go too,
        # or they'd be left behind as grey smudges when it closes. The peach cheeks stay.
        near = ndimage.binary_dilation(m, iterations=2)
        rim = near & a & (L > 0.45) & (sat < 0.3) & ~pink
        rim &= ((xx - cx) / (rx + 1.5)) ** 2 + ((yy - cy) / (ry + 1.5)) ** 2 <= 1
        m |= rim
    m = ndimage.binary_fill_holes(m)
    # A line of the face that runs on past the eye (the moth's head outline, the chimera's fur) keeps its
    # pixels near the eye too: dark pixels in the eye's outer ring joined, through dark, to dark beyond it.
    inner = ((xx - cx) / max(1.0, rx - 1.6)) ** 2 + ((yy - cy) / max(1.0, ry - 1.6)) ** 2 <= 1
    darkish = a & (L < sl - 0.15)
    ring = m & ~inner & darkish
    # Only a real line counts: near-black, and at least five pixels of it past the eye (the moth's soft purple
    # under-eye shading and its wing don't).
    outside = darkish & (L < 0.2) & ~m & ~(((xx - cx) / (rx + 1.2)) ** 2 + ((yy - cy) / (ry + 1.0)) ** 2 <= 1)
    lab, _ = ndimage.label(ring | outside, structure=np.ones((3, 3)))
    ids, counts = np.unique(lab[outside], return_counts=True)
    keep = {i for i, c in zip(ids, counts) if i and c >= 5}
    if keep:
        # Only what lies outside the eye's own box: inside it, an arc is the eye's own outline.
        box = (xx >= x0) & (xx < x1) & (yy >= y0) & (yy < y1)
        m &= ~(np.isin(lab, list(keep)) & ring & ~box)
    return m


# The eggs: two sheets of seven, one of nine and three of six (art/eggs/eggs_1.png ... eggs_6.png), in this order.
EGGS = [SPECIES[:7], SPECIES[7:14], SPECIES[14:23], SPECIES[23:29], SPECIES[29:35], SPECIES[35:41], SPECIES[41:]]
EGG_W, EGG_H = 34, 42
# Drawn one to a sheet, and so at a size of their own.
ALONE = {"jumper"}


def eggs():
    """Cuts the egg sheets into egg_<species>.png, all at one scale, standing on the ground line."""
    parts = []
    for n, names in enumerate(EGGS, start=1):
        path = os.path.join(ROOT, "art", "eggs", f"eggs_{n}.png")
        if not os.path.exists(path):
            # Not drawn yet: the app paints these eggs itself meanwhile.
            print("no egg sheet yet:", os.path.basename(path), file=sys.stderr)
            continue
        im, solid = load(path)
        for name, (s, e) in zip(names, figures(solid, count=len(names))):
            m = solid[:, s:e]
            ys = np.nonzero(m.any(axis=1))[0]
            xs = np.nonzero(m.any(axis=0))[0]
            x0, y0, x1, y1 = s + xs[0], ys[0], s + xs[-1] + 1, ys[-1] + 1
            part = im[y0:y1, x0:x1].copy()
            part[..., 3] = np.where(solid[y0:y1, x0:x1], part[..., 3], 0)
            parts.append((name, part))
    # The scale is set by the first twenty-three eggs, so the old ones keep their size when new sheets come
    # (the wisp's egg wears a flame and would shrink them all); the new ones are cut at that same scale.
    first = set(SPECIES[:23])
    k = min(min(EGG_W / p.shape[1], EGG_H / p.shape[0]) for name, p in parts if name in first)
    # The new sheets drew their eggs bigger: they are brought to the old ones' usual width.
    old_w = sorted(p.shape[1] for name, p in parts if name in first)
    new_w = sorted(p.shape[1] for name, p in parts if name not in first and name not in ALONE)
    k_new = old_w[len(old_w) // 2] / new_w[len(new_w) // 2] * k if new_w else k
    for name, part in parts:
        kk = k if name in first else min(38 / part.shape[1], EGG_H / part.shape[0]) if name in ALONE else k_new
        w, h = max(1, round(part.shape[1] * kk)), max(1, round(part.shape[0] * kk))
        sprite = np.zeros((SIZE, SIZE, 4), np.uint8)
        ox, oy = (SIZE - w) // 2, GROUND + 1 - h
        sprite[oy:oy + h, ox:ox + w] = crisp(part, w, h)
        outline(sprite)
        Image.fromarray(sprite, "RGBA").save(os.path.join(OUT, f"egg_{name}.png"))
        fine(part, w, h, ox, oy, f"egg_{name}")
    print("eggs scale", round(k, 4))


DETAIL = 2


def fine(part, w, h, ox, oy, name):
    """The same sprite DETAIL times finer (name@2x.png), standing exactly where the coarse one does:
    what the app shows, while the coarse one is what its code reads (eyes, hats, the top of the head)."""
    d = DETAIL
    sprite = np.zeros((SIZE * d, SIZE * d, 4), np.uint8)
    sprite[oy * d:(oy + h) * d, ox * d:(ox + w) * d] = crisp(part, w * d, h * d)
    outline(sprite)
    Image.fromarray(sprite, "RGBA").save(os.path.join(OUT, f"{name}@{d}x.png"))


# Parts the app puts on by itself (art/parts), sized (w, h) on the sprite grid: the kitsune's tail, one fanned
# out for every genre read; the dragon's books, the sprout's flowers, the chimera's patches, the magpie's gems.
PARTS = {"kitsune_tail": (22, 40), "part_book": (8, 24), "part_flower": (12, 12), "part_patch": (14, 14), "part_gem": (10, 10)}


def parts():
    for name, (pw, ph) in PARTS.items():
        im, solid = load(os.path.join(ROOT, "art", "parts", name + ".png"))
        ys, xs = np.nonzero(solid)
        part = im[ys.min():ys.max() + 1, xs.min():xs.max() + 1].copy()
        part[..., 3] = np.where(solid[ys.min():ys.max() + 1, xs.min():xs.max() + 1], part[..., 3], 0)
        k = min(pw / part.shape[1], ph / part.shape[0])
        w, h = max(1, round(part.shape[1] * k)), max(1, round(part.shape[0] * k))
        for d, suffix in ((1, ""), (DETAIL, f"@{DETAIL}x")):
            sprite = np.zeros((ph * d, pw * d, 4), np.uint8)
            ox, oy = (pw - w) // 2, ph - h
            sprite[oy * d:(oy + h) * d, ox * d:(ox + w) * d] = crisp(part, w * d, h * d)
            outline(sprite)
            Image.fromarray(sprite, "RGBA").save(os.path.join(OUT, f"{name}{suffix}.png"))


def main():
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(os.path.dirname(DEBUG), exist_ok=True)
    faces = []
    sheet = Image.new("RGBA", (SIZE * 4 * 3, SIZE * len(SPECIES) * 3), (40, 34, 56, 255))
    for row, sp in enumerate(SPECIES):
        if not os.path.exists(os.path.join(SRC, sp + ".png")):
            # Not drawn yet: the app paints a stand-in for it meanwhile (ui/pix/Strangers.kt).
            print("no sheet yet:", sp, file=sys.stderr)
            continue
        im, solid = load(os.path.join(SRC, sp + ".png"))
        runs = figures(solid)
        crops = []
        for s, e in runs:
            # A scrap of the neighbour left at the edge where touching figures were split.
            lab, n = ndimage.label(solid[:, s:e])
            if n > 1:
                sizes = ndimage.sum(solid[:, s:e], lab, range(1, n + 1))
                edge = set(np.unique(np.concatenate([lab[:, 0], lab[:, -1]]))) - {0}
                for i in edge:
                    if sizes[i - 1] < sizes.max() * 0.05:
                        solid[:, s:e][lab == i] = False
            m = solid[:, s:e]
            ys = np.nonzero(m.any(axis=1))[0]
            xs = np.nonzero(m.any(axis=0))[0]
            box = (s + xs[0], ys[0], s + xs[-1] + 1, ys[-1] + 1)
            crops.append(box)
        k = min(min(MAX_W / (b[2] - b[0]), MAX_H / (b[3] - b[1])) for b in crops)
        for st, box in zip(STAGES, crops):
            x0, y0, x1, y1 = box
            part = im[y0:y1, x0:x1].copy()
            part[..., 3] = np.where(solid[y0:y1, x0:x1], part[..., 3], 0)
            w, h = max(1, round((x1 - x0) * k)), max(1, round((y1 - y0) * k))
            arr = crisp(part, w, h)
            ox, oy = (SIZE - w) // 2, GROUND + 1 - h
            sprite = np.zeros((SIZE, SIZE, 4), np.uint8)
            sprite[oy:oy + h, ox:ox + w] = arr
            name = f"{sp}_{st}"
            if name in MEND:
                copy_eye(sprite, *MEND[name])
            outline(sprite)
            Image.fromarray(sprite, "RGBA").save(os.path.join(OUT, name + ".png"))
            fine(part, w, h, ox, oy, name)
            eyes = EYES.get(name)
            if eyes is None:
                found = find_eyes(part, solid[y0:y1, x0:x1])
                if found:
                    eyes = [(int(ox + a * k), int(oy + b * k), int(round(ox + c * k)), int(round(oy + d * k))) for a, b, c, d in found]
            if eyes:
                # Each eye's exact pixels, and its box tightened to them.
                lids = np.zeros((SIZE, SIZE, 4), np.uint8)
                tight = []
                for box in eyes:
                    m = eye_mask(sprite, box, glasses=sp in ("owlbear", "wyrm"), core=sp in ("tanuki", "sloth", "raccoon"))
                    if m is None or m.sum() < 4:
                        tight.append(box)
                        continue
                    # Never toward the other eye: the nose and the bridge between them stay.
                    others = [b for b in eyes if b != box]
                    for ob in others:
                        # The nose sits at the middle: each eye keeps a pixel clear of it on its side.
                        if ob[0] > box[0]:
                            mid = (box[2] + ob[0]) // 2
                            m[:, max(mid - 1, box[2]):] = False
                        else:
                            mid = (ob[2] + box[0]) // 2
                            m[:, :min(mid + 2, box[0])] = False
                    lids[m] = (255, 0, 255, 255)
                    ys, xs = np.nonzero(m)
                    tight.append((int(xs.min()), int(ys.min()), int(xs.max()) + 1, int(ys.max()) + 1))
                eyes = tight
                Image.fromarray(lids, "RGBA").save(os.path.join(OUT, name + "_eyes.png"))
                faces.append(name + " " + " ".join(f"{a} {b} {c} {d}" for a, b, c, d in eyes))
            else:
                print("no eyes found:", name, file=sys.stderr)
            # Debug: the sprite at 3x with its eyes boxed.
            big = Image.fromarray(sprite, "RGBA").resize((SIZE * 3, SIZE * 3), Image.NEAREST)
            col = STAGES.index(st)
            sheet.alpha_composite(big, (col * SIZE * 3, row * SIZE * 3))
            if eyes:
                over = np.array(Image.open(os.path.join(OUT, name + "_eyes.png")))
                over[..., 3] = np.where(over[..., 3] > 0, 150, 0)
                sheet.alpha_composite(Image.fromarray(over, "RGBA").resize((SIZE * 3, SIZE * 3), Image.NEAREST), (col * SIZE * 3, row * SIZE * 3))
            if eyes:
                px = sheet.load()
                for a, b, c, d in eyes:
                    for X in range(a * 3, c * 3):
                        for Y in (b * 3, d * 3 - 1):
                            px[col * SIZE * 3 + X, row * SIZE * 3 + Y] = (0, 255, 120, 255)
                    for Y in range(b * 3, d * 3):
                        for X in (a * 3, c * 3 - 1):
                            px[col * SIZE * 3 + X, row * SIZE * 3 + Y] = (0, 255, 120, 255)
        print(sp, "scale", round(k, 4), [(b[2] - b[0], b[3] - b[1]) for b in crops])
    with open(os.path.join(OUT, "faces.txt"), "w", encoding="utf-8", newline="\n") as f:
        f.write("# sprite  left eye x0 y0 x1 y1  right eye x0 y0 x1 y1 (written by tools/familiars.py)\n")
        f.write("\n".join(faces) + "\n")
    sheet.save(DEBUG)


FORMS = ["astral", "shadow", "bloom", "sage", "wild"]
FORMS_SRC = os.path.join(ROOT, "art", "forms")
FORMS_DEBUG = os.path.join(ROOT, "app", "build", "art", "forms.png")


def eyes_of(sp, name, sprite, part, psolid, k, ox, oy):
    """The eyes of a cut sprite: found in the drawing, tightened to their pixels; writes <name>_eyes.png."""
    found = find_eyes(part, psolid)
    # The forms' eyes are sometimes softer, or shaded by a hood: a second, looser look.
    for shine, ring, dl in ((210, 0.45, 0.36), (195, 0.35, 0.4)):
        if found:
            break
        found = find_eyes(part, psolid, shine, ring, dl)
    if not found:
        return None
    eyes = [(int(ox + a * k), int(oy + b * k), int(round(ox + c * k)), int(round(oy + d * k))) for a, b, c, d in found]
    masks, tight = [], []
    for box in eyes:
        m = eye_mask(sprite, box, glasses=sp in ("owlbear", "wyrm"), core=sp in ("tanuki", "sloth", "raccoon"))
        if m is None or m.sum() < 4:
            masks.append(None)
            tight.append(box)
            continue
        for ob in [b for b in eyes if b != box]:
            if ob[0] > box[0]:
                mid = (box[2] + ob[0]) // 2
                m[:, max(mid - 1, box[2]):] = False
            else:
                mid = (ob[2] + box[0]) // 2
                m[:, :min(mid + 2, box[0])] = False
        ys, xs = np.nonzero(m)
        masks.append(m)
        tight.append((int(xs.min()), int(ys.min()), int(xs.max()) + 1, int(ys.max()) + 1))
    # Glasses and hoods sometimes leave one eye found only in part, and it would close by half: that one is
    # made the mirror of its twin, around its own middle (#132).
    if len(tight) == 2:
        area = [(t[2] - t[0]) * (t[3] - t[1]) for t in tight]
        big = int(np.argmax(area)); small = 1 - big
        if masks[big] is not None and area[small] < area[big] * 0.6:
            bx0, by0, bx1, by1 = tight[big]
            w = bx1 - bx0
            cx = (eyes[small][0] + eyes[small][2]) / 2
            x0 = int(round(cx - w / 2))
            part = masks[big][by0:by1, bx0:bx1][:, ::-1]
            m = np.zeros((SIZE, SIZE), bool)
            x0 = max(0, min(SIZE - w, x0))
            m[by0:by1, x0:x0 + w] = part
            masks[small] = m
            tight[small] = (x0, by0, x0 + w, by1)
            print("mirrored eye:", name, file=sys.stderr)
    lids = np.zeros((SIZE, SIZE, 4), np.uint8)
    for m in masks:
        if m is not None:
            lids[m] = (255, 0, 255, 255)
    Image.fromarray(lids, "RGBA").save(os.path.join(OUT, name + "_eyes.png"))
    return tight


def matched_eyes(sp, st, name, sprite, plain_faces):
    """
    The plain sprite's eyes found again in its form (#132): the form keeps the face, so the patch around the plain
    eyes is slid and scaled over the form until it fits best. Glasses, hoods and starry cloaks fool a search for
    dark beads; the face itself doesn't change. Returns the boxes and writes <name>_eyes.png, or None.
    """
    ref_name = f"{sp}_{st}"
    if ref_name not in plain_faces:
        return None
    boxes = plain_faces[ref_name]
    ref = np.array(Image.open(os.path.join(OUT, ref_name + ".png")).convert("RGBA")).astype(float)
    lid_path = os.path.join(OUT, ref_name + "_eyes.png")
    lid = np.array(Image.open(lid_path))[..., 3] > 0 if os.path.exists(lid_path) else None
    x0 = min(b[0] for b in boxes) - 3; y0 = min(b[1] for b in boxes) - 3
    x1 = max(b[2] for b in boxes) + 3; y1 = max(b[3] for b in boxes) + 3
    x0, y0 = max(0, x0), max(0, y0)
    tpl = ref[y0:y1, x0:x1]
    eye = np.zeros(tpl.shape[:2], bool)
    for b in boxes:
        eye[b[1] - y0:b[3] - y0, b[0] - x0:b[2] - x0] = True
    tgt = sprite.astype(float)
    best = None
    for k in np.arange(0.75, 1.41, 0.05):
        th, tw = max(4, round(tpl.shape[0] * k)), max(4, round(tpl.shape[1] * k))
        yi = np.minimum((np.arange(th) / k).astype(int), tpl.shape[0] - 1)
        xi = np.minimum((np.arange(tw) / k).astype(int), tpl.shape[1] - 1)
        t = tpl[yi][:, xi]
        w = np.where(eye[yi][:, xi], 3.0, 1.0) * (t[..., 3] > 0)
        if th > SIZE or tw > SIZE:
            continue
        # Every placement at once: windows (oy, ox, th, tw, 4).
        win = np.lib.stride_tricks.sliding_window_view(tgt, (th, tw), axis=(0, 1)).transpose(0, 1, 3, 4, 2)
        d = np.abs(win[..., :3] - t[..., :3]).sum(axis=-1) + np.where(win[..., 3] > 0, 0, 300)
        sc = (d * w).sum(axis=(2, 3)) / w.sum()
        oy, ox = np.unravel_index(int(np.argmin(sc)), sc.shape)
        if best is None or sc[oy, ox] < best[0]:
            best = (float(sc[oy, ox]), k, int(ox), int(oy))
    score, k, ox, oy = best
    # Then each eye on its own, a few pixels either way: the forms set the eyes a little closer or further apart.
    shifts = []
    for b in boxes:
        ex0, ey0, ex1, ey1 = b[0] - 2, b[1] - 2, b[2] + 2, b[3] + 2
        sub = ref[max(0, ey0):ey1, max(0, ex0):ex1]
        th, tw = max(3, round(sub.shape[0] * k)), max(3, round(sub.shape[1] * k))
        yi = np.minimum((np.arange(th) / k).astype(int), sub.shape[0] - 1)
        xi = np.minimum((np.arange(tw) / k).astype(int), sub.shape[1] - 1)
        t = sub[yi][:, xi]
        w = (t[..., 3] > 0).astype(float) + 0.01
        px0 = int(round(ox + (max(0, ex0) - x0) * k)); py0 = int(round(oy + (max(0, ey0) - y0) * k))
        bestd = None
        for dy in range(-4, 5):
            for dx in range(-4, 5):
                yy, xx = py0 + dy, px0 + dx
                if yy < 0 or xx < 0 or yy + th > SIZE or xx + tw > SIZE:
                    continue
                win = tgt[yy:yy + th, xx:xx + tw]
                d = ((np.abs(win[..., :3] - t[..., :3]).sum(axis=2) + np.where(win[..., 3] > 0, 0, 300)) * w).sum() / w.sum()
                # Staying put is a little preferred: a match no better than that is no reason to move.
                d += (abs(dx) + abs(dy)) * 2
                if bestd is None or d < bestd[0]:
                    bestd = (d, dx, dy)
        shifts.append(bestd[1:] if bestd else (0, 0))
    out = [(int(round(ox + (b[0] - x0) * k)) + sx, int(round(oy + (b[1] - y0) * k)) + sy, int(round(ox + (b[2] - x0) * k)) + sx, int(round(oy + (b[3] - y0) * k)) + sy)
           for b, (sx, sy) in zip(boxes, shifts)]
    lids = np.zeros((SIZE, SIZE, 4), np.uint8)
    if lid is not None:
        ys, xs = np.nonzero(lid)
        for y, x in zip(ys, xs):
            # Which eye this pixel belongs to: the nearer box.
            i = int(np.argmin([abs(x - (b[0] + b[2]) / 2) + abs(y - (b[1] + b[3]) / 2) for b in boxes]))
            sx, sy = shifts[i]
            for yy in range(int(oy + (y - y0) * k), int(oy + (y + 1 - y0) * k + 0.999)):
                for xx in range(int(ox + (x - x0) * k), int(ox + (x + 1 - x0) * k + 0.999)):
                    yy2, xx2 = yy + sy, xx + sx
                    if 0 <= yy2 < SIZE and 0 <= xx2 < SIZE and sprite[yy2, xx2, 3] > 0:
                        lids[yy2, xx2] = (255, 0, 255, 255)
    # The rest of each eye next to the mask – the dark of it and its shine – so no edge of it stays open.
    m = lids[..., 3] > 0
    if m.any():
        rgb = sprite[..., :3].astype(int)
        L = lum(rgb)
        sat = (rgb.max(axis=2) - rgb.min(axis=2)) / np.maximum(rgb.max(axis=2), 1)
        eyeish = (sprite[..., 3] > 0) & ((L < 0.3) | ((L > 0.85) & (sat < 0.2)))
        reach = np.zeros_like(m)
        for (bx0, by0, bx1, by1) in out:
            reach[max(0, by0 - 1):by1 + 1, max(0, bx0 - 1):bx1 + 1] = True
        for _ in range(3):
            m = m | (ndimage.binary_dilation(m) & eyeish & reach)
        lids[m] = (255, 0, 255, 255)
        ys, xs = np.nonzero(m)
        # The boxes follow the mask, eye by eye.
        grown = []
        for (bx0, by0, bx1, by1) in out:
            sel = (xs >= bx0 - 1) & (xs < bx1 + 1) & (ys >= by0 - 1) & (ys < by1 + 1)
            grown.append((int(xs[sel].min()), int(ys[sel].min()), int(xs[sel].max()) + 1, int(ys[sel].max()) + 1) if sel.any() else (bx0, by0, bx1, by1))
        out = grown
        # One eye found only in part (the wyrm's far eye, behind its glasses): the mirror of its twin.
        if len(out) == 2:
            area = [(b[2] - b[0]) * (b[3] - b[1]) for b in out]
            big = int(np.argmax(area)); small = 1 - big
            if area[small] < area[big] * 0.5:
                bx0, by0, bx1, by1 = out[big]
                sx0, sy0, sx1, sy1 = out[small]
                w, h = bx1 - bx0, by1 - by0
                part = m[by0:by1, bx0:bx1][:, ::-1]
                cx, cy = (sx0 + sx1) // 2, (sy0 + sy1) // 2
                nx0 = max(0, min(SIZE - w, cx - w // 2)); ny0 = max(0, min(SIZE - h, cy - h // 2))
                m[sy0:sy1, sx0:sx1] = False
                m[ny0:ny0 + h, nx0:nx0 + w] |= part & (sprite[ny0:ny0 + h, nx0:nx0 + w, 3] > 0)
                lids[...] = 0
                lids[m] = (255, 0, 255, 255)
                out[small] = (nx0, ny0, nx0 + w, ny0 + h)
                print("mirrored eye:", name, file=sys.stderr)
    Image.fromarray(lids, "RGBA").save(os.path.join(OUT, name + "_eyes.png"))
    return out, score


def forms(only=None):
    """
    Cuts the forms sheets (art/forms/<species>.png: the adult in the top row, the ancient below, a column per form,
    #132) into <species>_<stage>_<form>.png, sized like the species' own adult and ancient, and adds their faces.
    """
    if not os.path.isdir(FORMS_SRC):
        return
    faces_path = os.path.join(OUT, "faces.txt")
    lines = [l for l in open(faces_path, encoding="utf-8").read().splitlines() if l.strip()]
    plain_faces = None
    def mine(n):
        return any(n.endswith("_" + f) for f in FORMS) and (not only or n.split("_")[0] in only)
    all_lines = lines
    lines = [l for l in lines if l.startswith("#") or not mine(l.split()[0])]
    plain_faces = {l.split()[0]: [tuple(map(int, l.split()[1 + 4 * i:5 + 4 * i])) for i in range((len(l.split()) - 1) // 4)]
                   for l in all_lines if not l.startswith("#")}
    sheet = Image.new("RGBA", (SIZE * 10 * 2, SIZE * len(SPECIES) * 2), (40, 34, 56, 255))
    for row, sp in enumerate(SPECIES):
        path = os.path.join(FORMS_SRC, sp + ".png")
        if (only and sp not in only) or not os.path.exists(path):
            continue
        im, solid = load(path)
        # Two rows, split where the fewest pixels are around the middle.
        prof = solid.sum(axis=1)
        h = len(prof)
        lo, hi = h * 3 // 10, h * 7 // 10
        cut = lo + int(np.argmin(prof[lo:hi]))
        cells = []
        for r0, r1 in ((0, cut), (cut, h)):
            band = solid[r0:r1]
            for s, e in figures(band, count=5):
                lab, n = ndimage.label(band[:, s:e])
                if n > 1:
                    sizes = ndimage.sum(band[:, s:e], lab, range(1, n + 1))
                    edge = set(np.unique(np.concatenate([lab[:, 0], lab[:, -1]]))) - {0}
                    for i in edge:
                        if sizes[i - 1] < sizes.max() * 0.05:
                            band[:, s:e][lab == i] = False
                m = band[:, s:e]
                ys = np.nonzero(m.any(axis=1))[0]
                xs = np.nonzero(m.any(axis=0))[0]
                cells.append((s + xs[0], r0 + ys[0], s + xs[-1] + 1, r0 + ys[-1] + 1))
        # The scale: the five adults as tall, on the whole, as the species' own adult; never past the sprite.
        def height(name):
            a = np.array(Image.open(os.path.join(OUT, name + ".png")))[..., 3] > 0
            ys = np.nonzero(a.any(axis=1))[0]
            return ys[-1] - ys[0] + 1
        want = height(f"{sp}_adult")
        k = float(np.median([want / (b[3] - b[1]) for b in cells[:5]]))
        k = min(k, min(min(MAX_W / (b[2] - b[0]), MAX_H / (b[3] - b[1])) for b in cells))
        for i, box in enumerate(cells):
            st = "adult" if i < 5 else "ancient"
            form = FORMS[i % 5]
            x0, y0, x1, y1 = box
            part = im[y0:y1, x0:x1].copy()
            part[..., 3] = np.where(solid[y0:y1, x0:x1], part[..., 3], 0)
            w, hh = max(1, round((x1 - x0) * k)), max(1, round((y1 - y0) * k))
            arr = crisp(part, w, hh)
            ox, oy = (SIZE - w) // 2, GROUND + 1 - hh
            sprite = np.zeros((SIZE, SIZE, 4), np.uint8)
            sprite[oy:oy + hh, ox:ox + w] = arr
            outline(sprite)
            name = f"{sp}_{st}_{form}"
            Image.fromarray(sprite, "RGBA").save(os.path.join(OUT, name + ".png"))
            fine(part, w, hh, ox, oy, name)
            eyes = EYES.get(name)
            if eyes is None:
                got = matched_eyes(sp, st, name, sprite, plain_faces)
                if got:
                    eyes = got[0]
                    print(f"matched {name} {got[1]:.0f}", file=sys.stderr)
                else:
                    eyes = eyes_of(sp, name, sprite, part, solid[y0:y1, x0:x1], k, ox, oy)
            if eyes:
                lines.append(name + " " + " ".join(f"{a} {b} {c} {d}" for a, b, c, d in eyes))
            else:
                print("no eyes found:", name, file=sys.stderr)
            big = Image.fromarray(sprite, "RGBA").resize((SIZE * 2, SIZE * 2), Image.NEAREST)
            sheet.alpha_composite(big, (i * SIZE * 2, row * SIZE * 2))
            if eyes:
                px = sheet.load()
                for a, b, c, d in eyes:
                    for X in range(a * 2, c * 2):
                        for Y in (b * 2, d * 2 - 1):
                            px[i * SIZE * 2 + X, row * SIZE * 2 + Y] = (0, 255, 120, 255)
        print("forms", sp, "scale", round(k, 4))
    with open(faces_path, "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(lines) + "\n")
    os.makedirs(os.path.dirname(FORMS_DEBUG), exist_ok=True)
    sheet.save(FORMS_DEBUG)


if __name__ == "__main__":
    if sys.argv[1:2] == ["forms"]:
        forms(sys.argv[2:])
    else:
        main()
        eggs()
        parts()
        forms()
