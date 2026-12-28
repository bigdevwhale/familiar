"""
Draws each familiar's five grown forms with the Codex CLI image tool: one sheet per species, the adult in the
top row and the ancient in the bottom one, a column per form (astral, shadow, bloom, sage, wild).
The species' own sheet (art/familiars/<species>.png) goes along as the reference.

    python tools/forms.py                 # every species still missing
    python tools/forms.py kitsune slime   # only these (redrawn even if present)
    python tools/forms.py -j 3            # three at a time

Writes art/forms/<species>.png. Codex saves into ~/.codex/generated_images/<session>/; the session id is read
from its output, so parallel runs never pick up each other's images.
"""
import re
import shutil
import subprocess
import sys
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "art" / "familiars"
OUT = ROOT / "art" / "forms"
GEN = Path.home() / ".codex" / "generated_images"

SPECIES = ["mimic", "kitsune", "slime", "dragon", "phoenix", "griffin", "owlbear", "moth",
           "tanuki", "sprout", "ghost", "wyrm", "chimera", "magpie",
           "hydra", "bayun", "snail", "salamander", "automaton", "pixie", "raven", "sphinx", "owlet",
           "wisp", "lovebirds", "ferret", "kraken", "hare", "sloth",
           "toad", "mouse", "raccoon", "myna", "yeti", "tortoise",
           "chameleon", "spider", "bumblebee", "bowerbird", "werewolf", "bat", "jumper"]

FORMS = [
    ("ASTRAL", "a creature of the night sky: a few tiny star specks in its fur or skin, a small crescent or "
               "constellation mark, crystal-clear shards or a faint starry mane; cool deep blue and soft violet accents"),
    ("SHADOW", "a creature of dusk and secrets: wisps of dark smoke trailing from its edges, a hooded or cloaked look, "
               "a sly calm expression; muted plum, slate and charcoal accents"),
    ("BLOOM", "a creature of a spring garden: small flowers and petals growing on it, a few green leaves and a little "
              "vine; soft rose and fresh green accents"),
    ("SAGE", "a creature of old libraries: tiny round spectacles, a small scholar's ruff or tasselled cap, a scroll "
             "or a little book with it; warm ochre, parchment and brown accents"),
    ("WILD", "a creature of the deep forest: moss and ferns on its back, small twig antlers or feathers, a leaf here "
             "and there; earthy moss green and bark brown accents"),
]


def prompt(species: str) -> str:
    forms = "\n".join(f"{i + 1}) {name.lower()}: {desc}" for i, (name, desc) in enumerate(FORMS))
    return f"""Use your image generation tool to create ONE image. Do nothing else (no file copying, no other files).

The attached image is the sprite sheet of a familiar called «{species}» for a cozy reading app: four growth stages
left to right (baby, young, adult, ancient) on a magenta background.

Make a NEW sprite sheet of the same familiar grown up in five different FORMS.
Layout: 5 columns x 2 rows of equal cells on a flat solid pure magenta (#FF00FF) background. Top row: the ADULT
stage; bottom row: the ANCIENT stage (bigger and more majestic than the adult, like in the reference). One creature
per cell, centred, standing on the cell's bottom area, with a clear margin; nothing touches the cell borders.
No text, no grid lines, no frames, no shadows on the background, no ground, no extra creatures.

Columns, left to right, are the forms:
{forms}

Each form is a real redesign of the creature's shape and details (fur, horns, ears, tail, wings, markings), not a
recolour: someone should tell the five forms apart at a glance. But it is clearly still the same species with the
same face, the same big eyes (two eyes per head, open, looking at the viewer), the same body plan and exactly as many
heads, legs, arms, wings and tails as in the reference. The creature keeps its own natural colours; the form adds
accents. No faces on objects.
Style: exactly the reference's style – detailed pixel art with crisp pixels, a clean dark outline, 3-4 tone shading,
cute and cozy. Muted, gentle palette, not neon; one subject per cell, not every surface decorated, no sparkles
flying around, no glow halos."""


def image_of(text: str):
    m = re.search(r"session id:\s*([0-9a-f-]{36})", text)
    if not m:
        return None
    d = GEN / m.group(1)
    pngs = sorted(d.glob("*.png"), key=lambda p: p.stat().st_mtime) if d.exists() else []
    return pngs[-1] if pngs else None


def run(species: str):
    dst = OUT / f"{species}.png"
    r = subprocess.run([shutil.which("codex.cmd") or "codex", "exec", "--skip-git-repo-check", "--sandbox", "read-only",
                        "-i", str(SRC / f"{species}.png"), "-"],
                       input=prompt(species), text=True, encoding="utf-8", capture_output=True, cwd=str(ROOT))
    p = image_of(r.stdout + r.stderr)
    if p is None:
        print("FAIL", species, (r.stdout + r.stderr)[-300:].replace("\n", " "), flush=True)
        return
    shutil.copy(p, dst)
    print("ok", species, flush=True)


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    args = sys.argv[1:]
    jobs = 1
    if "-j" in args:
        i = args.index("-j"); jobs = int(args[i + 1]); del args[i:i + 2]
    want = args or [s for s in SPECIES if not (OUT / f"{s}.png").exists()]
    with ThreadPoolExecutor(jobs) as ex:
        list(ex.map(run, want))


if __name__ == "__main__":
    main()
