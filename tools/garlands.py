"""
Cuts the drawn garlands and woods for the shelf of spines (ui/books/ShelfDecor.kt: Trim, Wood).

    python tools/garlands.py

art/garlands/<name>.png, a strip drawn on flat magenta: keyed out and cropped to the strip, then brought down to
GARLAND_H pixels high -> resources/shelf/garland_<name>.png. The app repeats it along the plank, every other copy
mirrored, so its ends needn't meet.
art/woods/<name>.png, a texture filling the picture: a band across its middle, WOOD_W pixels wide ->
resources/shelf/wood_<name>.png. The app lays it over the front of each plank.
"""
import glob
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from scenery import ART, RES, cutout  # noqa: E402

GARLAND_H = 128
WOOD_W = 768
# The middle part of the wood picture kept: wide and short like a plank's face.
WOOD_BAND = 0.34


# Pink on purpose: these keep their colours whole; the others lose any magenta wherever it soaked in.
PINK = {"cranes", "bunting", "lavender"}


def despill(a, reach=3, everywhere=False):
    """The magenta a painted edge soaked up: near the cut-out's edge (or [everywhere]), pink pixels lose it, the
    pinkest go."""
    clear = a[..., 3] == 0
    near = np.ones_like(clear) if everywhere else clear.copy()
    for _ in range(0 if everywhere else reach):
        grown = near.copy()
        grown[1:] |= near[:-1]; grown[:-1] |= near[1:]
        grown[:, 1:] |= near[:, :-1]; grown[:, :-1] |= near[:, 1:]
        near = grown
    rgb = a[..., :3].astype(int)
    spill = np.minimum(rgb[..., 0], rgb[..., 2]) - rgb[..., 1]
    edge = near & ~clear & (spill > 0)
    gone = edge & (spill > 70)
    rgb[edge, 0] -= spill[edge]
    rgb[edge, 2] -= spill[edge]
    a[..., :3] = rgb.clip(0, 255).astype(np.uint8)
    a[gone, 3] = 0
    return a


def garlands():
    out = os.path.join(RES, "shelf")
    os.makedirs(out, exist_ok=True)
    for path in sorted(glob.glob(os.path.join(ART, "garlands", "*.png"))):
        name = os.path.splitext(os.path.basename(path))[0]
        strip = cutout(path)
        h, w = strip.shape[:2]
        # Painted, not pixel art: shrunk smoothly with soft edges. What was magenta takes the outline's dark brown
        # first, so the edge pixels average into the outline rather than into a pink fringe.
        strip = despill(strip.copy(), everywhere=name not in PINK)
        strip[strip[..., 3] == 0, :3] = (58, 36, 24)
        im = Image.fromarray(strip, "RGBA")
        small = im.resize((max(1, round(w * GARLAND_H / h)), GARLAND_H), Image.LANCZOS)
        a = np.array(small)
        a[..., 3] = np.where(a[..., 3] < 24, 0, a[..., 3])
        Image.fromarray(a, "RGBA").save(os.path.join(out, f"garland_{name}.png"), optimize=True)
        print(f"garland_{name}: {w}x{h} -> {small.width}x{GARLAND_H}")


def woods():
    out = os.path.join(RES, "shelf")
    for path in sorted(glob.glob(os.path.join(ART, "woods", "*.png"))):
        name = os.path.splitext(os.path.basename(path))[0]
        im = Image.open(path).convert("RGB")
        w, h = im.size
        # A little in from the edges, where a drawing may have a frame or a shadow it was told not to have.
        x0, x1 = int(w * 0.04), int(w * 0.96)
        band = int(h * WOOD_BAND)
        y0 = (h - band) // 2
        part = im.crop((x0, y0, x1, y0 + band))
        part = part.resize((WOOD_W, round(WOOD_W * band / (x1 - x0))), Image.BOX)
        part.save(os.path.join(out, f"wood_{name}.png"), optimize=True)
        print(f"wood_{name}: {part.width}x{part.height}")


WALL_SIDE = 1254
WALL_BLEND = 0.16


def seamless(im):
    """Repeats down the shelf with no edge to see (the pictures are drawn as even patterns, so this leaves no
    ghost): a band at the foot is faded in over the top, and the last line runs on into the first."""
    a = np.asarray(im).astype(np.float32)
    h = a.shape[0]
    band = int(h * WALL_BLEND)
    out = a[: h - band].copy()
    t = np.linspace(0, 1, band, dtype=np.float32)
    t = (t * t * (3 - 2 * t))[:, None, None]
    out[:band] = a[h - band:] * (1 - t) + a[:band] * t
    return Image.fromarray(out.clip(0, 255).astype(np.uint8), "RGB")


def walls():
    """The shelf backgrounds: the middle square, the size of the first three, as JPEG with the app's drawables."""
    out = os.path.join(os.path.dirname(RES), "res", "drawable-nodpi")
    for path in sorted(glob.glob(os.path.join(ART, "walls", "*.png"))):
        name = os.path.splitext(os.path.basename(path))[0]
        im = Image.open(path).convert("RGB")
        w, h = im.size
        side = min(w, h)
        im = im.crop(((w - side) // 2, (h - side) // 2, (w + side) // 2, (h + side) // 2))
        im = seamless(im.resize((WALL_SIDE, WALL_SIDE), Image.LANCZOS))
        im.save(os.path.join(out, f"shelf_{name}.jpg"), quality=86, optimize=True, progressive=True)
        print(f"shelf_{name}: {w}x{h} -> {im.width}x{im.height}")


if __name__ == "__main__":
    garlands()
    woods()
    walls()
