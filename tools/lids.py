"""
Measures the eyelids of new sprites for app/src/main/resources/familiars/lids.txt (#152): each eye's centre and
radii on the fine @2x picture, and the fur above it that a shut lid is painted in.

    python tools/lids.py chameleon spider         add or replace these species' lines
    python tools/lids.py --check mimic tortoise   compare with the lines there now, change nothing

Starts from the eye boxes tools/familiars.py wrote into faces.txt (80px), finds the dark of each eye round the box's
centre on the @2x picture, and gives both eyes of a pair the same size, as the app wants.
"""
import os
import sys

import numpy as np
from PIL import Image
from scipy import ndimage

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "app", "src", "main", "resources", "familiars")
FACES = os.path.join(RES, "faces.txt")
LIDS = os.path.join(RES, "lids.txt")


def faces():
    out = {}
    for line in open(FACES, encoding="utf-8"):
        if line.startswith("#") or not line.strip():
            continue
        f = line.split()
        v = list(map(int, f[1:]))
        out[f[0]] = [v[i:i + 4] for i in range(0, len(v), 4)]
    return out


def eye(img, box):
    """Centre and half-size of the dark of one eye on the @2x picture, from its 80px box."""
    x0, y0, x1, y1 = (c * 2 for c in box)
    pad = 3
    a = img[max(0, y0 - pad):y1 + pad, max(0, x0 - pad):x1 + pad]
    rgb = a[..., :3].astype(float)
    lum = (0.3 * rgb[..., 0] + 0.59 * rgb[..., 1] + 0.11 * rgb[..., 2]) / 255
    solid = a[..., 3] > 128
    # The eye: its dark iris and the shine inside it.
    dark = solid & (lum < max(0.32, np.percentile(lum[solid], 30) if solid.any() else 0.32))
    lab, n = ndimage.label(ndimage.binary_closing(dark, iterations=2))
    cx, cy = (x0 + x1) / 2, (y0 + y1) / 2
    if n:
        oy, ox = max(0, y0 - pad), max(0, x0 - pad)
        best = max(range(1, n + 1), key=lambda i: (lab == i).sum())
        ys, xs = np.nonzero(lab == best)
        if len(xs) >= 6:
            return (ox + (xs.min() + xs.max()) / 2, oy + (ys.min() + ys.max()) / 2,
                    (xs.max() - xs.min()) / 2 + 1, (ys.max() - ys.min()) / 2 + 1)
    return cx, cy, (x1 - x0) / 2, (y1 - y0) / 2


def fur(img, cx, cy, r):
    """The colour of the skin round the top of the eye, what a shut lid is made of: the ring just outside it."""
    pts = []
    for y in range(int(cy - r - 4), int(cy) + 1):
        for x in range(int(cx - r - 4), int(cx + r + 5)):
            d = ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5
            if r + 1 <= d <= r + 4 and 0 <= x < img.shape[1] and 0 <= y < img.shape[0] and img[y, x, 3] > 200:
                rr, g, b = img[y, x, :3].astype(int)
                l = (0.3 * rr + 0.59 * g + 0.11 * b) / 255
                if 0.2 < l < 0.95:
                    pts.append((rr, g, b))
    if not pts:
        return "806060"
    rr, g, b = np.median(np.array(pts), axis=0).astype(int)
    return f"{rr:02x}{g:02x}{b:02x}"


def measure(name, boxes):
    img = np.array(Image.open(os.path.join(RES, name + "@2x.png")).convert("RGBA"))
    eyes = [eye(img, b) for b in boxes]
    out = []
    for i in range(0, len(eyes) - 1, 2):
        (lx, ly, _, _), (rx_, ry_, _, _) = eyes[i], eyes[i + 1]
        # Round lids, as big as the hand-measured ones come out from the eye boxes: half the box and a little.
        side = min(min(b[2] - b[0], b[3] - b[1]) for b in boxes[i:i + 2])
        r = round(side * 0.5 + 3.5)
        # One level unless the face really is tilted.
        if abs(ly - ry_) <= 3:
            ly = ry_ = (ly + ry_) / 2
        out.append(f"{round(lx)} {round(ly)} {round(rx_)} {round(ry_)} {r} {r} {fur(img, (lx + rx_) / 2 - (rx_ - lx) / 2, ly, r)}")
    return name + " " + " ".join(out)


def main():
    args = sys.argv[1:]
    check = "--check" in args
    species = [a for a in args if not a.startswith("--")]
    f = faces()
    names = [n for n in f if n.split("_")[0] in species and len(f[n]) >= 2]
    lines = open(LIDS, encoding="utf-8").read().splitlines()
    have = {l.split()[0]: l for l in lines if l and not l.startswith("#")}
    new = {n: measure(n, f[n]) for n in names}
    if check:
        for n in names:
            print("now ", have.get(n, "-"))
            print("made", new[n])
        return
    kept = [l for l in lines if not (l and not l.startswith("#") and l.split()[0] in new)]
    with open(LIDS, "w", encoding="utf-8", newline="\n") as out:
        out.write("\n".join(kept + [new[n] for n in names]) + "\n")
    print(len(new), "lines for", ", ".join(species))


if __name__ == "__main__":
    main()
