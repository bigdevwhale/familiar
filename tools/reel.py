"""
Builds the short vertical reel «Он каменеет» from real phone recordings of the demo build.

    python tools/reel.py            reel/out/stone.mp4 and a contact sheet reel/out/stone_sheet.png

Sources live in reel/raw/ (1080x2340 screen recordings and screenshots made with the demo build,
`-Pdemo -Pdrawn -Pdemolang=ru -Pdemoidle=N`). Every scene crops a 9:16 window out of the phone screen
(below the status bar), moves it from one rectangle to another for a slow push-in, and lays a caption over it.
"""
import os
import subprocess
import sys

from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RAW = os.path.join(ROOT, "reel", "raw")
OUT = os.path.join(ROOT, "reel", "out")
W, H, FPS = 1080, 1920, 30
SW, SH, STATUS = 1080, 2340, 110  # phone screen and its status bar
FONT = r"C:\Windows\Fonts\segoeuib.ttf"
# Captions stay between 250 px from the top and 420 px from the bottom (the Reels/TikTok buttons).
CAPTION_Y = 1290

# A scene: source (mp4 or png), where it starts in the source, how long it lasts in the reel, how fast the
# source plays, the window at its start and end as (centre x, centre y, width), captions as (from, to, text, size),
# and whether it opens with a white flash.
SCENES = [
    # The hook: the cover drawn with Codex (reel/art/cover.png), set into a phone-sized frame by cover_screen().
    dict(src="cover_screen.png", at=0.0, dur=1.6, a=(540, 1070, 1080), b=(540, 1000, 960),
         cap=[(0.0, 1.6, "он каменеет, если не читать", 92)]),
    dict(src="idle0.png", at=0.0, dur=2.2, a=(540, 1070, 1080), b=(540, 720, 780),
         cap=[(0.15, 2.2, "нашлось приложение для чтения", 80)]),
    dict(src="idle0.mp4", at=2.6, dur=2.2, a=(540, 700, 640), b=(540, 700, 580),
         cap=[(0.0, 1.1, "тут живёт питомец", 84), (1.1, 2.2, "и ест ману со страниц", 84)]),
    dict(src="idle4.mp4", at=0.5, dur=0.75, a=(540, 700, 580), b=(540, 700, 560), flash=True,
         cap=[(0.0, 2.25, "а если не читать —", 84)]),
    dict(src="idle5.mp4", at=0.5, dur=0.75, a=(540, 700, 560), b=(540, 700, 540), flash=True,
         cap=[(-0.75, 1.5, "а если не читать —", 84)]),
    dict(src="idle6.mp4", at=0.5, dur=0.75, a=(540, 700, 540), b=(540, 700, 520), flash=True,
         cap=[(-1.5, 0.75, "а если не читать —", 84)]),
    dict(src="revive.mp4", at=0.3, dur=2.4, a=(540, 690, 500), b=(540, 700, 430), flash=True,
         cap=[(0.0, 1.2, "он КАМЕНЕЕТ", 110), (1.2, 2.4, "от лап вверх", 96)]),
    dict(src="revive.mp4", at=2.7, dur=1.5, a=(540, 1000, 1000), b=(540, 1000, 920),
         cap=[(0.3, 1.5, "так. ладно", 90)]),
    dict(src="revive.mp4", at=13.6, dur=3.0, speed=3.6, a=(540, 1420, 1000), b=(540, 1420, 900),
         cap=[(0.0, 3.0, "в этом Familiar хватает пары страниц", 78)]),
    dict(src="revive.mp4", at=29.0, dur=3.4, a=(540, 600, 900), b=(540, 560, 640), flash=True,
         cap=[(0.2, 1.7, "ОН ОЖИЛ", 120), (1.7, 3.4, "и стал золотым??", 96)]),
    dict(src="revive.mp4", at=38.2, dur=1.8, a=(540, 1350, 1000), b=(540, 1350, 920),
         cap=[(0.0, 1.8, "ещё и медаль дали", 90)]),
    dict(src="alive_after.mp4", at=0.3, dur=2.8, a=(540, 720, 780), b=(540, 1070, 1080),
         cap=[(0.2, 2.8, "я теперь боюсь не читать", 90)]),
]


def window(cx, cy, w):
    h = w * H / W
    x0 = min(max(cx - w / 2, 0), SW - w)
    y0 = min(max(cy - h / 2, STATUS), SH - h)
    return x0, y0, x0 + w, y0 + h


def ease(t):
    return t * t * (3 - 2 * t)


def frames(scene):
    """The scene's source frames at the reel's rate, as 1080x2340 images."""
    n = round(scene["dur"] * FPS)
    path = os.path.join(RAW, scene["src"])
    if path.endswith(".png"):
        im = Image.open(path).convert("RGB")
        for _ in range(n):
            yield im
        return
    speed = scene.get("speed", 1.0)
    cmd = ["ffmpeg", "-v", "error", "-ss", str(scene["at"]), "-i", path,
           "-t", str(scene["dur"] * speed + 0.5), "-vf", f"setpts=PTS/{speed},fps={FPS},scale={SW}:{SH}",
           "-f", "rawvideo", "-pix_fmt", "rgb24", "-"]
    p = subprocess.Popen(cmd, stdout=subprocess.PIPE, stderr=subprocess.DEVNULL)
    size = SW * SH * 3
    last = None
    for _ in range(n):
        buf = p.stdout.read(size)
        if len(buf) == size:
            last = Image.frombytes("RGB", (SW, SH), buf)
        yield last
    p.stdout.close()
    p.wait()


_fonts = {}


def caption(img, text, size, pop):
    font = _fonts.setdefault(size, ImageFont.truetype(FONT, size))
    d = ImageDraw.Draw(img)
    # Wrap to 900 px.
    lines, line = [], ""
    for word in text.split():
        trial = (line + " " + word).strip()
        if d.textlength(trial, font=font) > 900 and line:
            lines.append(line)
            line = word
        else:
            line = trial
    lines.append(line)
    layer = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    ld = ImageDraw.Draw(layer)
    lh = size * 1.18
    y = CAPTION_Y - lh * len(lines) / 2
    # A dark rounded plate behind the words, so they read over any screen.
    pad = size * 0.32
    widest = max(ld.textlength(ln, font=font) for ln in lines)
    ld.rounded_rectangle((W / 2 - widest / 2 - pad, y - pad * 0.55, W / 2 + widest / 2 + pad, y + lh * len(lines) + pad * 0.55),
                         radius=size * 0.3, fill=(12, 10, 18, 215))
    for ln in lines:
        ld.text((W / 2, y + lh / 2), ln, font=font, anchor="mm", fill="white",
                stroke_width=max(5, size // 12), stroke_fill="black")
        y += lh
    if pop < 1:
        # Pops in: from 80% to full size over a few frames.
        s = 0.8 + 0.2 * ease(pop)
        box = layer.getbbox()
        if box:
            part = layer.crop(box)
            part = part.resize((max(1, round(part.width * s)), max(1, round(part.height * s))), Image.LANCZOS)
            layer = Image.new("RGBA", (W, H), (0, 0, 0, 0))
            cx, cy = (box[0] + box[2]) / 2, (box[1] + box[3]) / 2
            layer.paste(part, (round(cx - part.width / 2), round(cy - part.height / 2)), part)
    img.paste(layer, (0, 0), layer)


def render(scene, t0):
    n = round(scene["dur"] * FPS)
    for i, src in enumerate(frames(scene)):
        u = ease(i / max(1, n - 1))
        a, b = scene["a"], scene["b"]
        c = [a[k] + (b[k] - a[k]) * u for k in range(3)]
        img = src.crop(tuple(round(v) for v in window(*c))).resize((W, H), Image.LANCZOS)
        t = i / FPS
        for (f, to, text, size) in scene["cap"]:
            if f <= t < to:
                caption(img, text, size, min(1.0, (t - max(f, 0)) * FPS / 5) if f >= 0 else 1.0)
        if scene.get("flash") and i < 4:
            img = Image.blend(img, Image.new("RGB", (W, H), "white"), [0.85, 0.55, 0.3, 0.1][i])
        yield img


def cover_screen():
    """The Codex cover filled into a 1080x2340 'screen', and the cover for the post with its title."""
    art = Image.open(os.path.join(ROOT, "reel", "art", "cover.png")).convert("RGB")
    s = max(W / art.width, H / art.height)
    art = art.resize((round(art.width * s), round(art.height * s)), Image.LANCZOS)
    art = art.crop(((art.width - W) // 2, (art.height - H) // 2, (art.width - W) // 2 + W, (art.height - H) // 2 + H))
    screen = Image.new("RGB", (SW, SH), art.getpixel((5, 5)))
    screen.paste(art, (0, STATUS))
    screen.save(os.path.join(RAW, "cover_screen.png"))
    post = art.copy()
    caption(post, "он каменеет, если не читать", 96, 1.0)
    post.save(os.path.join(OUT, "stone_cover.png"))


def main():
    os.makedirs(OUT, exist_ok=True)
    cover_screen()
    out = os.path.join(OUT, "stone.mp4")
    enc = subprocess.Popen(
        ["ffmpeg", "-v", "error", "-y", "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", f"{W}x{H}", "-r", str(FPS),
         "-i", "-", "-f", "lavfi", "-i", "anullsrc=r=44100:cl=stereo", "-shortest",
         "-c:v", "libx264", "-preset", "slow", "-crf", "17", "-pix_fmt", "yuv420p", "-movflags", "+faststart",
         "-c:a", "aac", "-b:a", "128k", out],
        stdin=subprocess.PIPE)
    sheet = []
    t0 = 0.0
    for scene in SCENES:
        for i, img in enumerate(render(scene, t0)):
            enc.stdin.write(img.tobytes())
            # One still per caption, for the contact sheet.
            if any(abs(i / FPS - max(f, 0) - 0.3) < 0.5 / FPS for (f, _, _, _) in scene["cap"]):
                sheet.append(img.resize((270, 480)))
        t0 += scene["dur"]
    enc.stdin.close()
    enc.wait()
    cols = 6
    rows = (len(sheet) + cols - 1) // cols
    s = Image.new("RGB", (cols * 270, rows * 480), "black")
    for i, im in enumerate(sheet):
        s.paste(im, ((i % cols) * 270, (i // cols) * 480))
    s.save(os.path.join(OUT, "stone_sheet.png"))
    print(f"{out}: {t0:.1f} s")


if __name__ == "__main__":
    sys.exit(main())
