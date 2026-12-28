"""
Draws the pictures the app still lacks with Codex's image tool, one at a time, and cuts them for the app.

    python tools/draw.py                 what is drawn and what is still missing
    python tools/draw.py all             draw everything missing, then cut it (familiars.py, scenery.py)
    python tools/draw.py badges          one group: familiars, eggs, room, badges
    python tools/draw.py hydra clock     only these pictures
    python tools/draw.py hydra --again   draw one again, over what is there
    python tools/draw.py badges --dry    print the prompts and draw nothing

Codex must be logged in with image generation on (`codex exec` is run read-only; it leaves each picture
in ~/.codex/generated_images/<session>/, from where it is copied into art/). Every picture is asked for on
flat magenta (#FF00FF), which the cutting tools key out, and with one picture of the app's own as a
reference for the style.
"""
import glob
import os
import re
import shutil
import subprocess
import sys
import time

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ART = os.path.join(ROOT, "art")
MADE = os.path.join(os.path.expanduser("~"), ".codex", "generated_images")

STYLE = (
    "Cute chibi pixel art for a cosy reading app about magical familiars, in exactly the style of the attached "
    "reference picture: chunky pixels, a dark plum outline, soft shading with a few tones per colour, warm storybook "
    "colours. The background is one flat pure magenta, #FF00FF, with nothing else on it: no floor, no shadow, no "
    "glow, no text, no letters, no numbers, no frame. Never use magenta or hot pink in the drawing itself. "
)

FAMILIAR = (
    "A wide sheet with ONE familiar drawn FOUR times in a single row, left to right, as it grows: baby, young, adult, "
    "ancient. Each one is bigger and more elaborate than the one before, all four face the viewer, sit or stand "
    "upright on the same ground line, and are clearly separated by empty magenta (they never touch or overlap). "
    "Every one has a round head, two big round dark glossy eyes each with one white shine, pink blush on the cheeks "
    "and a small open smile. "
)

# name: what it is, in the colours the app's rare and form recolourings expect (ui/pix/Drawn.kt).
FAMILIARS = {
    # Drawn again: the first sheet came in huge stair-step pixels with a soft glow, and blurred when cut down.
    "slime": "A friendly round green slime, a jelly dome, in fresh leaf green (not yellow, not neon) with a darker "
             "green rim of shading and ONE clean white highlight on top. It is solid and opaque, not glowing and not "
             "see-through, drawn with clean sharp edges and a crisp dark outline like the reference, at the same fine "
             "pixel size as the reference, never in big blocky pixels. Leave the lower middle of its body a plain even "
             "green with nothing on it (things it swallows are shown there by the app). Baby: a small low dome. "
             "Young: rounder, with one small drip at its side. Adult: bigger, with two little nubs on top. Ancient: "
             "large, wearing a small gold crown with a red gem.",
    "hydra": "A baby hydra: a plump jade teal-green dragonet with a cream belly and tiny horns. Baby: one head. Young: "
             "two heads. Adult: three heads. Ancient: five heads, the middle one wearing a small gold crown. Only the "
             "middle head has big open eyes; the side heads are smaller, on short necks, with happy closed eyes "
             "(curved lines).",
    "bayun": "The storyteller cat of Russian fairy tales: a fluffy smoky blue-grey cat with a cream muzzle and a big "
             "striped tail. Baby: a kitten. Young: a thin gold chain collar. Adult: holds a small closed book. Ancient: "
             "a heavy gold chain round the neck, a longer mane, sitting on a stack of two old books.",
    "snail": "A snail with a butter-yellow body and a coral-pink spiral shell. Its face is on the front of the body "
             "(eyes on the face, not on stalks), with two short feelers on top of the head. Baby: a plain little "
             "shell. Young: the shell has a tiny round door. Adult: the shell is a little house with a window and a "
             "chimney. Ancient: a cosy cottage shell with a lit window, moss on the roof and a wisp of white smoke.",
    "salamander": "A fire salamander: ember-orange with a pale yellow belly and a small flame at the tip of its tail. "
                  "Baby: tiny, one spark. Young: a row of little flames down its back. Adult: bigger flames and "
                  "glowing spots. Ancient: a crest of tall flames like a crown, embers floating close to it.",
    "automaton": "A small clockwork robot made of warm brass with dark iron joints, a round head and an antenna with "
                 "a red bulb. Baby: a wind-up toy with a key in its back. Young: gears showing at its sides. Adult: "
                 "a round glowing yellow lamp in its chest. Ancient: ornate engraved brass, two antennae, a bigger "
                 "bright chest lamp.",
    "pixie": "A tiny fairy with lilac hair, a lilac petal dress and pale mint-green translucent wings, floating a "
             "little above the ground. Baby: curled in a flower bud with tiny wings. Young: small wings, bare feet. "
             "Adult: larger wings, holding a tiny book. Ancient: four wings, a crown of small white flowers, a few "
             "sparkles close to her.",
    "raven": "A raven with deep indigo-blue feathers with lighter blue highlights and a dark grey beak. Baby: a round "
             "fluffy chick. Young: sleeker, a white quill feather held under one wing. Adult: a rolled paper scroll "
             "under its wing. Ancient: larger, with a ruff of long feathers and an ink bottle beside its feet.",
    "sphinx": "A sphinx cub: a sandy-gold lion cub with a tufted tail. Baby: a plain cub. Young: a small teal and "
              "gold striped headcloth (a nemes). Adult: the headcloth and small folded feathered wings. Ancient: "
              "large wings, the headcloth, and a broad gold collar.",
    "owlet": "Clearly a BIRD, not a cat or a fox: a round owl with feathered wings instead of arms, a small yellow hooked beak (no nose, no whiskers, no mouth with teeth), two short feathered ear tufts and bird feet with three toes. A post owlet: a warm brown baby owl with a cream face disc and small ear tufts. Baby: a fluffy chick "
             "holding one white letter. Young: a little blue postman's cap. Adult: the cap and a blue satchel full of "
             "letters. Ancient: the cap with a gold badge, a bulging satchel and a sealed scroll under its wing.",
    # Twelve more, 2026-11-30: four genres without a familiar, habits, and the season.
    "wisp": "A will-o'-the-wisp: a small round spirit made of soft pale cyan light with a teardrop flame tail on top, "
            "floating a little above the ground, its body glowing gently (but keep clean edges and the dark outline). "
            "Baby: a tiny spark. Young: a bigger flame with two little sparks orbiting it. Adult: holds a tiny "
            "lantern. Ancient: a crown of three blue flames and a few floating sparks close to it.",
    "lovebirds": "A PAIR of lovebird parrots sitting side by side and touching, drawn as ONE figure: fresh leaf-green "
                 "feathers, peach-orange faces and small red beaks, feathered wings and bird feet. Both have the big "
                 "eyes and blush. Baby: two fluffy chicks in a little nest. Young: two young birds leaning on each "
                 "other. Adult: holding a small pink heart between them. Ancient: on a small swing, each with a "
                 "tiny gold crown, a thin pink ribbon tying their two tails together in a small bow just under the "
                 "seat (no big bow hanging below).",
    "ferret": "A ferret detective: a long slim sandy-tan ferret with a cream face mask and a darker tail tip, "
              "with exactly four legs in all (two front paws, two hind feet; never extra paws). Baby: "
              "a tiny kit. Young: a small brown deerstalker cap. Adult: the cap and a magnifying glass in its paw. "
              "Ancient: the cap, a brown cape over its shoulders and a curved pipe.",
    "kraken": "A baby kraken: a round soft violet-purple octopus with lighter suckers and six short curly tentacles. "
              "Baby: tiny, sitting in a little puddle. Young: a small sailor hat. Adult: the hat and a rolled map in "
              "one tentacle. Ancient: a captain's hat with a gold anchor, a spyglass and a small gold earring.",
    "hare": "A marathon hare: a light sandy-beige hare with long upright ears (one slightly bent), a cream belly and "
            "big feet. Baby: a tiny leveret. Young: a red sweatband on its head. Adult: the sweatband and a runner's "
            "bib on its chest: a white square with a small red book drawn on it (no letters, no digits). Ancient: a gold medal on a ribbon and a laurel "
            "wreath round its ears.",
    "sloth": "A sloth: warm brown fur with a cream face and dark eye patches, long arms with three small claws, a "
             "sleepy happy smile, but both eyes always fully open, big and round. Baby: tiny, hugging a leaf. Young: hanging from a short branch. Adult: in a small "
             "striped hammock with an open book on its tummy. Ancient: wrapped in a cosy blanket, a cup of tea, "
             "moss and a small flower on its head.",
    "toad": "A fortune-teller toad: a plump moss-green toad with a pale yellow belly and warty spots. Baby: a "
            "tiny toadlet. Young: a small purple headscarf. Adult: the scarf and a small crystal ball in front of "
            "it. Ancient: a purple robe with gold stars and a crystal ball; nothing in its mouth.",
    "mouse": "A chronicler mouse: a small soft grey mouse with round pink ears, a cream belly and a thin long tail. "
             "Baby: a tiny pup. Young: holds a white quill. Adult: the quill and a small notebook held turned towards itself, as if "
             "reading it (the viewer sees its cover). Ancient: round reading glasses, a tall candle beside it and a "
             "scroll, also turned towards itself.",
    "raccoon": "A raccoon: grey fur with a black eye mask, a cream muzzle and a striped ringed tail. Baby: a tiny kit. "
               "Young: holds a bookmark. Adult: a small backpack with a book poking out. Ancient: sits on a pile of "
               "three books, wearing a little round cap, holding a shiny trinket.",
    "myna": "Clearly a BIRD: a myna, glossy blue-black feathers with a bright yellow beak and a yellow patch round "
            "the eyes, feathered wings and bird feet. Baby: a fluffy chick. Young: a tiny round "
            "pin with a flag on its chest. Adult: a little satchel of "
            "dictionaries. Ancient: a scarf of many colours and a small globe beside it.",
    "yeti": "A baby yeti: a fluffy white snow creature with pale blue skin on the face, palms and feet, small round "
            "ears. Baby: tiny and round. Young: a red knitted scarf. Adult: the scarf and a steaming mug. Ancient: "
            "the scarf, a knitted hat with a pom-pom and snowflakes on its fur.",
    "tortoise": "An ancient tortoise: a moss-green tortoise with a tan belly and a warm brown domed shell with "
                "lighter plates. Baby: a tiny hatchling with a piece of eggshell on its head. Young: a small leaf on "
                "the shell. Adult: a little moss garden on the shell. Ancient: a long white beard, the shell covered "
                "in moss with a tiny tree, round glasses.",
    # Six more, 2026-12-20, for what came in 1.24 and 1.25: the cast of a book and its bonds, favourite lines, the
    # shelf studio, a familiar reborn in another form, the dusk in the den's window.
    "chameleon": "A chameleon actor: a soft mint-green chameleon with a cream belly, a small rounded crest on its head "
                 "and a tail curled into a spiral. Its two eyes are big, round and on the front of its face like the "
                 "reference (not on turrets). Baby: tiny, sitting on a leaf. Young: a small feathered carnival "
                 "half-mask (just eye holes, no face drawn on it) pushed up on its head. Adult: a white ruffled collar "
                 "like an old stage actor and a rolled script in its paw. Ancient: a red velvet cape with a gold "
                 "clasp, a small stage king's crown, its skin in soft patches of a few colours as if it had played "
                 "many parts.",
    "spider": "A little weaver spider, cute and never scary: a round plush body in soft dusty lavender with a cream "
              "belly and EXACTLY EIGHT short, stubby, fuzzy legs, four on each side; only two eyes (no extra eyes), "
              "no fangs. Baby: tiny, dangling from one silver thread. Young: hugging a small ball of silver thread. "
              "Adult: sitting in front of a small round web of bright silver threads, holding two knitting needles. "
              "Ancient: a large round web behind it with little knots shaped like hearts and stars on it, a cosy "
              "knitted shawl round its shoulders.",
    "bumblebee": "A fat fluffy bumblebee: honey-yellow and dark brown stripes, a fuzzy cream collar, two small "
                 "translucent pale blue wings and two short curled antennae, standing on two little legs. Baby: tiny "
                 "and round, sitting in one honeycomb cell. Young: carries a small clay honey pot. Adult: the pot and "
                 "a little white quill tucked behind an antenna. Ancient: a small gold crown, sitting on a piece of "
                 "honeycomb with golden honey dripping from it.",
    "bowerbird": "Clearly a BIRD, and NOT dark or blue (the app already has a dark blue magpie and an indigo raven): "
                 "a great bowerbird, slim and upright, with warm olive-green and golden-brown feathers, a cream chest "
                 "with small scalloped markings, a small bright lilac crest at the back of its head, a short curved "
                 "pale grey beak, a fairly long tail, feathered wings and bird feet. It loves to decorate with BLUE "
                 "things: only its treasures are blue, never its feathers. Baby: a fluffy olive chick holding one "
                 "small blue bead. Young: a little blue flower tucked under its wing. Adult: standing in front of a "
                 "small arch of twigs (its bower) hung with blue beads and a shell. Ancient: a grand arch of twigs "
                 "decorated with blue ribbons, beads, a blue feather and a tiny lantern, and a small gold medallion on "
                 "its chest.",
    "werewolf": "Clearly a WOLF PUP, never a cat or a fox: a dog-like face with a clearly longer pointed muzzle (a "
                "real snout sticking out in front of the face) and a big round black dog nose on its tip, no cat "
                "whiskers, a thick fluffy ruff of fur round the neck, big heavy puppy paws, ears set wide on the "
                "head, a long bushy tail with a dark tip. Silver-grey fur with a cream chest and muzzle and a pale "
                "crescent-moon-shaped patch of fur on its forehead. Still chibi and cute, with the big round eyes. "
                "Baby: a tiny round pup. Young: a little red neckerchief. Adult: sitting up, shaggier, the "
                "neckerchief and a round pendant shaped like a full moon. Ancient: a big shaggy mane, a dark blue "
                "cloak held by a silver full-moon clasp, howling-wolf proud pose but still facing the viewer.",
    "bat": "A fruit bat: soft cocoa-brown fur, a fluffy cream tummy, big rounded ears, a little fox-like face, "
           "leathery wings in warm dusky brown, standing upright (never upside down). Baby: tiny, wrapped in its own "
           "wings like a blanket. Young: holding a small orange paper lantern. Adult: wings half open, the lantern "
           "and a tiny striped scarf. Ancient: a dusk-blue cape with small gold stars, a crescent moon charm on a "
           "cord and a glowing amber lantern.",
    # The hero spider of 2026-12-26, for comics and manga (#150). Not a copy of anybody's hero: his own colours.
    "jumper": "A little jumping spider who is a comic-book superhero, cute and never scary, and clearly NOT any "
              "existing superhero. Drawn in the reference's visible chunky square pixels with stair-stepped edges, not "
              "smooth illustration lines. A round plush body in soft teal-blue fur with a cream belly. Only two eyes (no "
              "extra eyes), no fangs, no web pattern, no emblem, nothing red, no hands with fingers. LEGS: EXACTLY EIGHT "
              "short, stubby, fuzzy legs in every one of the four drawings, count them: four on the left side and four on "
              "the right side, never more. A leg that holds something or rests on the hip is ONE OF the eight, not an "
              "extra arm. Baby: tiny and round, no mask, a small mustard-yellow kerchief tied round the neck. Young: a "
              "short mustard-yellow cape and a thin light mustard-yellow domino mask round the eyes; the dark round eyes "
              "stand out clearly on the light mask. Adult: the same light mask and a longer cape behind the body, the "
              "uppermost leg of each side resting on its hip in a hero's pose, the other three of each side on the "
              "ground. Ancient: a grand cape with a gold clasp, the light mask, the uppermost left leg raised with an "
              "ink brush in it, the uppermost right leg on the hip, the other three of each side on the ground; "
              "nothing beside it.",
}

EGGS = (
    "A wide sheet with NINE different eggs in a single row, left to right, all the same size, standing upright on "
    "the same ground line and clearly separated by empty magenta. No faces on the eggs. In this order: "
    "1) a jade teal-green egg with a scaly pattern; 2) a smoky blue-grey egg with a thin gold chain round it; "
    "3) a butter-yellow egg with a coral-pink spiral on it; 4) an ember-orange egg with yellow flame marks; "
    "5) a brass egg with rivets and a small wind-up key on top; 6) a lilac egg with two tiny mint leaves like wings; "
    "7) a deep indigo-blue egg with one dark feather stuck to it; 8) a sandy-gold egg with teal and gold stripes; "
    "9) a warm brown speckled egg with a small blue stamp on it."
)

# The twelve that came on 2026-11-30, six to a sheet (art/eggs/eggs_4.png, eggs_5.png).
EGGS_4 = (
    "A wide sheet with SIX different eggs in a single row, left to right, all the same size, standing upright on "
    "the same ground line and clearly separated by empty magenta. No faces on the eggs. In this order: "
    "1) a pale cyan egg with a soft inner glow and a little flame on top; 2) a leaf-green egg with two small peach "
    "hearts; 3) a sandy-tan egg with a tiny magnifying glass mark; 4) a violet egg with curly tentacle marks; "
    "5) a sandy-beige egg with two long ear shapes painted on it; 6) a warm brown egg with a green leaf on top."
)
EGGS_5 = (
    "A wide sheet with SIX different eggs in a single row, left to right, all the same size, standing upright on "
    "the same ground line and clearly separated by empty magenta. No faces on the eggs. In this order: "
    "1) a moss-green warty egg with a few gold stars; 2) a soft grey egg with a quill feather mark; "
    "3) a grey egg with a black mask stripe and ringed bands; 4) a glossy blue-black egg with a yellow band; "
    "5) a white fluffy egg with pale blue snowflakes; 6) an egg patterned like a brown tortoise shell."
)
# The six of 2026-12-20 (art/eggs/eggs_6.png).
EGGS_6 = (
    "A wide sheet with SIX different eggs in a single row, left to right, all the same size, standing upright on "
    "the same ground line and clearly separated by empty magenta. No faces on the eggs. In this order: "
    "1) a mint-green egg with soft patches of a few other colours; 2) a dusty lavender egg with a thin silver web "
    "over it; 3) an egg with honey-yellow and dark brown stripes; 4) a glossy deep blue egg with a small twig and a "
    "blue bead on it; 5) a silver-grey fluffy egg with a pale crescent moon; 6) a dusky brown egg with two small "
    "folded wing shapes and an orange dusk band."
)

# The hero spider's, alone (art/eggs/eggs_7.png).
EGGS_7 = (
    "ONE egg alone in the middle of the picture, standing upright, exactly in the shape, proportions and pixel size of "
    "the eggs of the reference sheet. No face on it. A deep teal-blue egg with an orange band of zigzag lightning round "
    "the middle, and a tiny mustard-yellow cape tied round its top with a small knot, hanging down at the back so that it "
    "shows at both sides. Nothing on it may look like eyes, a mask or a face."
)

# What a genre added later needs besides its familiar (#150): (folder, reference, prompt without the style).
GENRE = {
    "find_ink_brush": ("finds", "find_quill.png",
        "ONE small keepsake alone in the middle of the picture, drawn like the reference, filling most of it: a Japanese "
        "ink brush with a short bamboo handle and a black wet tip, lying diagonally, with one round black ink drop."),
    "badges_11": ("badges", "badges_10.png",
        "ONE small emblem alone in the middle of the picture: a simple, bold object that reads at a glance when shrunk "
        "to a tiny icon: a jagged yellow comic-book burst shape with an orange rim and a small white speech balloon "
        "over it. Only the object itself: no medal, no ring, no ribbon."),
    "dream_comics": ("dreams", "dream_poetry.png", None),
}
DREAM_COMICS = (
    "Cosy pixel art in exactly the style, size (3:2) and level of detail of the attached reference picture; it fills the "
    "WHOLE picture, no magenta, no frame, no text, no letters. A dream after reading comics and manga: quiet night "
    "rooftops of a small old town under a big pale moon, the sky divided into three slanting comic panels by thin cream "
    "gutters, each panel a different time of night (indigo, violet, warm dusk orange), a few round paper lanterns, "
    "a mustard-yellow cape caught on a chimney and waving in the wind. No people, no animals. Calm, few details."
)
BACKDROP = (
    "A soft, quiet photograph in portrait format (1:2), natural window light, shallow depth of field, muted warm colours: "
    "a few worn paperback comics and manga stacked on a wooden table, seen from the side by their page edges and spines, "
    "an ink brush and a small dish of black ink beside them, a dim blurred room behind. Nothing readable: no text, no "
    "letters, no pictures of characters. No people. Calm and simple."
)

PIECE = (
    "ONE object for the familiar's den, alone in the middle of the picture, seen from the front and a little from "
    "above like furniture in a cosy pixel-art room, filling most of the picture. "
)

# name: (what it is, how it is shaped in its spot)
ROOM = {
    "fireplace": "A small stone fireplace with a wooden mantel, logs burning with bright yellow-orange flames, a "
                 "candlestick and two books on the mantel. Taller than wide.",
    "aquarium": "A round glass aquarium on a small wooden stand, with a tiny friendly purple kraken inside, bubbles "
                "and a green water plant. Taller than wide.",
    "mushrooms": "A cluster of five glowing blue and teal mushrooms of different heights growing from a mossy log. "
                 "About as wide as tall.",
    "clock": "A wooden cuckoo clock for the wall, with a little roof, a round face (no numbers, just dots), a small "
             "open door with a bird, and two hanging pine-cone weights. Taller than wide.",
    "map": "An old parchment map of imaginary lands pinned to the wall: an island, a mountain, a sea serpent, a "
           "dotted route and a red X, in a thin wooden frame. A little wider than tall.",
    "dreamcatcher": "A dreamcatcher hanging from a short string: a wooden hoop with a web, a few beads and three "
                    "feathers hanging down. Taller than wide.",
    "rug_moss": "A soft oval rug of green moss with small white flowers and two little red mushrooms on it, seen "
                "from above at a low angle so it lies flat on the floor. Much wider than tall (about 5 to 1).",
    "fireflies": "A glass jar with a cork lid, with five glowing yellow-green fireflies inside. Taller than wide.",
    "yarn": "A ball of soft blue yarn with a loose thread trailing from it. A little wider than tall.",
    "plush": "A small stuffed toy dragon sewn from green cloth with visible stitches, button eyes and a red felt "
             "wing, sitting. About as wide as tall.",
}

DEN = (
    "The inside of an EMPTY room, exactly the same view, proportions (4:3) and layout as the attached reference "
    "picture of the attic den: a back wall facing the viewer with bare space on the left for a window and on the "
    "right for a shelf, and a floor across the bottom fifth of the picture whose line is at the same height as in "
    "the reference. No furniture, no window, no creatures, no text. This one fills the whole picture: there is NO "
    "magenta anywhere. "
)

# name: (what the room is, by day, by night)
DENS = {
    "tower": ("A wizard's tower room: curved grey-blue stone walls, a wooden beam ceiling, a worn stone floor with a "
              "few flagstones, small brass star charts carved into the stones.",
              "By day: soft cool daylight, pale stones.",
              "By night: dark blue shadows, a faint warm candle glow from below, the stones deep indigo."),
    "burrow": ("A burrow under a hill: round earthen walls panelled with warm honey-coloured wood, a low arched "
               "ceiling with roots hanging from it, a floor of wide wooden boards.",
               "By day: warm golden light, cosy and bright.",
               "By night: deep brown shadows, a faint amber glow, the wood dark and warm."),
}

SHELF_PIECE = (
    "ONE small ornament that stands on a bookshelf between books, alone in the middle of the picture, seen straight "
    "from the front, standing upright on its flat base, filling most of the picture's height. Its base is flat and "
    "level, so it stands on a plank. "
)

# Things for the shelf of spines (ui/books/ShelfDecor.kt), the first six drawn again from the ones drawn in code.
SHELF = {
    "plant": "A leafy green house plant in a terracotta pot. Taller than wide.",
    "candles": "Three cream candles of different heights on a small brass dish, each with a lit yellow flame. A little wider than tall.",
    "crystal": "A cluster of pointed violet amethyst crystals on a small rock. About as tall as wide.",
    "hourglass": "An hourglass with a dark wooden frame and golden sand running down. Taller than wide.",
    "globe": "A small globe of the world, blue seas and green lands, on a brass stand. Taller than wide.",
    "bookend": "A grey stone bookend shaped like an arch with a golden crescent moon carved in it. Taller than wide.",
    "teapot": "A round blue and white porcelain teapot with a wisp of steam. Wider than tall.",
    "potions": "Three small glass potion bottles with corks, one red, one green, one blue, standing together. About as tall as wide.",
    "owl": "A small carved wooden owl figurine with big round eyes. Taller than wide.",
    "dragon": "A small green dragon figurine curled up asleep on a tiny pile of gold coins. Wider than tall.",
    "lamp": "A brass reading lamp with a green glass shade, its bulb lit. Taller than wide.",
    "cactus": "A round little cactus with a pink flower on top, in a small white pot. Taller than wide.",
    "skull": "A friendly cartoon skull with a short lit candle melting on top of it. About as tall as wide.",
    "terrarium": "A glass dome terrarium on a wooden base, with moss, a tiny fern and a red mushroom inside. About as tall as wide.",
}

GARLAND = (
    "ONE long garland that hangs from the front edge of a wooden bookshelf plank, seen straight from the front, "
    "stretched across the WHOLE width of the picture from the very left edge to the very right edge, in a band across "
    "the middle of the picture. Its top is one straight level line (where it is fixed under the plank) and everything "
    "else hangs down from it. It is the same all along, a pattern that repeats evenly, so copies of it can be put side "
    "by side. It is no taller than a fifth of the picture's width. Nothing above it, no plank, no wall. "
)

# The garlands are painted like the shelf figurines (art/studio): not pixel art.
GARLAND_STYLE = (
    "In the quiet painting style of the attached reference picture: a modest hand-made illustration, thin uneven "
    "ink line, flat soft watercolour and gouache washes in a muted, harmonious palette, a little paper texture, "
    "simple shapes with few details. Not glossy, not shiny, no gradients, no glow, no 3D rendering, no dramatic "
    "highlights, nothing too perfect or symmetrical: it should look painted by a person, like a picture in an old "
    "children's book. Not pixel art. The background is one flat pure magenta, #FF00FF, with nothing else on it: no "
    "shadow, no glow, no text, no frame. Never use magenta or hot pink in the drawing itself. "
)

# Garlands along the front of the planks (ui/books/ShelfDecor.kt, Trim), drawn as strips the app repeats.
GARLANDS = {
    "lights": "A string of small round fairy light bulbs in warm gold, cream and soft peach, each bulb hanging right "
              "on a THICK, clearly drawn dark green cord that sags in shallow even loops; the cord is bold and unbroken.",
    "ivy": "Trailing ivy: a vine along the top with heart-shaped green leaves, and strands of different lengths "
           "hanging down from it.",
    "bunting": "Bunting: a string of small triangular cloth pennant flags pointing down, in muted cream, sage green, "
               "dusty rose and mustard yellow, some with tiny polka dots.",
    "autumn": "An autumn garland of maple and oak leaves in orange, red and gold, with a few acorns, hanging in "
              "shallow loops.",
    "winter": "A winter pine garland: green fir sprigs with red holly berries, small pinecones and tiny golden bells "
              "hanging from it.",
    "lavender": "Dried flowers: small bundles of lavender, wheat and little white wildflowers tied with twine, "
                "hanging heads down from a twine cord.",
    "stars": "Small golden paper stars and silver crescent moons, each hanging on its own BOLD, clearly drawn brown "
             "string of a different length from a thick twine cord along the top; every string is plainly visible.",
    "lanterns": "A string of tiny round paper lanterns in muted red, orange and cream, on a thin cord.",
    "moss": "Soft green moss growing over the edge, with tiny red and brown mushrooms and little ferns hanging down "
            "from it.",
    "cranes": "Small paper origami cranes in pastel pink, mint, lilac and pale yellow, each hanging on its own BOLD, "
              "clearly drawn brown string of a different length from a thick twine cord along the top; every string is plainly visible.",
}

WOOD = (
    "A texture, not a scene: the flat front face of a bookshelf plank, seen straight on, filling the WHOLE picture "
    "edge to edge with nothing else in it (no magenta, no background, no frame, no shadow, no objects, no text). "
    "The grain runs left to right, the light is even all over, and it can be repeated side by side. "
)

WOOD_STYLE = ("In exactly the painting style of the attached reference picture: hand-painted gouache, clean illustrated "
              "NON-pixel-art storybook style, tactile brush strokes, smooth grain lines, warm rich colours, soft golden "
              "light. No pixels, no blocky edges. ")

# Wood for the planks (ui/books/ShelfDecor.kt, Wood): the front face of a board.
WOODS = {
    "oak": "Warm golden-brown oak with a clear open grain.",
    "walnut": "Rich dark chocolate-brown walnut with a wavy grain.",
    "cherry": "Reddish cherry wood, warm and glossy, with a fine grain.",
    "ebony": "Near-black ebony with faint dark brown streaks, smooth and polished.",
    "birch": "Pale creamy birch, light and smooth, with a soft faint grain.",
    "painted": "Wood painted cream white, the paint a little worn and chipped at places, warm wood showing through.",
    "driftwood": "Weathered silver-grey driftwood, sun-bleached, with deep soft grain lines.",
    "carved": "Dark wood with a carved vine of leaves running along it, inlaid with thin gold, like an old library.",
}

WALL = (
    "A wallpaper for the wall behind a bookshelf, in exactly the painting style of the attached reference picture: soft "
    "hand-painted gouache on textured paper, muted harmonious colours, gentle light, calm and low in contrast, so that "
    "rows of book spines stand out well in front of it. It is an even ALL-OVER PATTERN that repeats seamlessly from top "
    "to bottom: the bottom edge continues straight into the top edge, the colour of the ground is the same at the top "
    "and at the bottom, and things are spread evenly over the whole picture. No horizon, no ground, no single large "
    "object, no focal point, no moon, no sun. It fills the WHOLE square picture edge to edge with no frame, no border, "
    "no text, no people, no animals, no books, no shelves. "
)

# Backgrounds behind the shelf (ui/books/ShelfCanvas.kt, shelfWallResource), cut by tools/garlands.py and made to
# repeat down the shelf there.
WALLS = {
    "dusk": "Dusk: a soft lavender and rose evening sky full of small drifting peach-gold clouds and a few faint tiny stars.",
    "fern": "Fern fronds and maidenhair leaves in soft greens spread evenly over a deep forest green ground, a few tiny fireflies.",
    "honey": "A honey-ochre wallpaper with thin curling rust-brown vines, small leaves and little cream five-petal flowers.",
    "spring": "Spring: thin branches of pale pink cherry blossom spread evenly over a soft blush and cream ground, a few falling petals.",
    "summer": "Summer: small daisies, poppies, cornflowers and sprigs of grass scattered evenly over a warm pale cream-yellow ground.",
    "autumn": "Autumn: maple and oak leaves in rust, amber and gold falling evenly over a warm terracotta ground.",
    "winter": "Winter: soft snowflakes of different sizes and a few small frosted fir sprigs spread evenly over a dusty blue ground.",
    "night": "Night: a deep indigo and violet sky with soft drifting clouds and many tiny stars spread evenly, a few faint constellations.",
    "sea": "The sea: rows of soft stylised waves in teal and pale turquoise with little white crests, repeating evenly.",
    "damask": "An old library's wallpaper: an elegant damask pattern in deep bottle green with faded gold, slightly worn.",
    "rain": "Rain: thin slanting rain streaks and small round raindrops over a soft blue-grey ground with blurred warm light spots.",
}

BADGE = (
    "A wide sheet with SEVEN small emblems in a single row, left to right, all the same size, each a simple, bold "
    "object that reads at a glance when shrunk to a tiny icon, clearly separated by empty magenta. Only the objects "
    "themselves: no medal, no ring, no ribbon, no badge shape around them. In this order: "
)
BADGE_LAST = (
    "A wide sheet with TWO small emblems side by side, the same size, each a simple, bold object that reads at a "
    "glance when shrunk to a tiny icon, clearly separated by empty magenta. Only the objects themselves: no medal, "
    "no ring, no ribbon. In this order: "
)

# In the order of tools/scenery.py BADGES (and domain/Feats.kt), seven to a sheet.
BADGES = [
    ("books", "a stack of three closed books"), ("pages", "a single curling paper page"), ("hours", "an hourglass"),
    ("day_pages", "an open book with a small sun rising over it"), ("brick", "one very thick red book, heavy as a brick"),
    ("little", "a tiny thin book with a small feather on it"), ("month_books", "a wall calendar page with a small book on it"),

    ("one_day", "a closed book with a yellow lightning bolt across it"), ("listen", "a pair of big headphones"),
    ("reread", "a book with a circular arrow round it"), ("streak", "a bright flame"),
    ("days", "a calendar page with a green tick"), ("nights", "a crescent moon with two stars"), ("mornings", "a rising sun with rays"),

    ("midnight", "a round clock with both hands pointing straight up and a small star"), ("rituals", "a lit candle in a holder"),
    ("long_sit", "a candle burned down low in a pool of wax"), ("quiet", "a feather resting on a closed book"),
    ("fires", "burning logs with flames"), ("rain", "a rain cloud with drops"), ("weekends", "a teacup with steam next to a small book"),

    ("full_months", "a calendar page covered in gold stars"), ("comeback", "a red-gold phoenix feather rising from a little grey ash"),
    ("candles", "a candle on a small blue shield"), ("year_goal", "a green laurel wreath with a gold star in it"),
    ("genres", "a fan of five book spines in five different colours"), ("fantasy", "a blue wizard's hat with stars"),
    ("scifi", "a small rocket taking off"),

    ("mystery", "a magnifying glass"), ("horror", "a little black bat with yellow eyes"), ("romance", "a red heart with an arrow through it"),
    ("adventure", "a sailing ship"), ("classic", "a quill pen in an inkwell"), ("history", "a broken Greek column"),
    ("nonfiction", "a glowing light bulb"),

    ("poetry", "a small golden lyre"), ("series", "three matching books standing side by side, tied with a ribbon"),
    ("author", "a feather pen writing a wavy line on paper"), ("authors", "three feather pens in a pot"),
    ("rated", "a scroll with one gold star on it"), ("five_stars", "five gold stars in an arc"),
    ("quotes", "a speech bubble with big quotation marks in it"),

    ("notes", "a pencil and a small note page"), ("want", "a tall wobbly pile of books with a ribbon bookmark"),
    ("abandoned", "a closed book with a little white flag stuck in it"), ("formats", "a book wearing headphones"),
    ("own", "a wooden shelf plank with a hanging name tag"), ("library", "a full bookcase"), ("pets", "a paw print"),

    ("grown", "a small paw print next to a big paw print"), ("ancient", "a gold crown with a soft glow"),
    ("forms", "five gems in five colours arranged in a star"), ("traits", "two theatre masks, one happy and one grumpy"),
    ("mana", "a round flask of glowing blue potion"), ("starters", "three different eggs in a nest"),
    ("companion", "two hearts linked together"),

    ("guests", "an envelope with a red wax seal"), ("shiny", "a sparkling white four-pointed star"),
    ("finds", "an open wooden casket with a glint inside"), ("seasonal", "a snowflake, an orange leaf and a daisy together"),
    ("treasure", "a pile of gold coins and trinkets"), ("dreams", "a fluffy dream cloud with a small moon"),
    ("furniture", "a cosy red armchair"),

    ("quests", "a rolled scroll with a guild seal"), ("items", "a green jelly cube with a little key inside it"),
]
PER_SHEET = 7


class Job:
    def __init__(self, name, group, target, ref, prompt):
        self.name, self.group, self.target, self.ref, self.prompt = name, group, target, ref, prompt


def jobs():
    out = []
    for name, what in FAMILIARS.items():
        out.append(Job(name, "familiars", os.path.join(ART, "familiars", name + ".png"), os.path.join(ART, "familiars", "kitsune.png"),
                       STYLE + FAMILIAR + what))
    out.append(Job("eggs_3", "eggs", os.path.join(ART, "eggs", "eggs_3.png"), os.path.join(ART, "eggs", "eggs_1.png"), STYLE + EGGS))
    out.append(Job("eggs_4", "eggs", os.path.join(ART, "eggs", "eggs_4.png"), os.path.join(ART, "eggs", "eggs_1.png"), STYLE + EGGS_4))
    out.append(Job("eggs_5", "eggs", os.path.join(ART, "eggs", "eggs_5.png"), os.path.join(ART, "eggs", "eggs_1.png"), STYLE + EGGS_5))
    out.append(Job("eggs_6", "eggs", os.path.join(ART, "eggs", "eggs_6.png"), os.path.join(ART, "eggs", "eggs_1.png"), STYLE + EGGS_6))
    out.append(Job("eggs_7", "eggs", os.path.join(ART, "eggs", "eggs_7.png"), os.path.join(ART, "eggs", "eggs_6.png"), STYLE + EGGS_7))
    for name, (folder, ref, what) in GENRE.items():
        out.append(Job(name, "genre", os.path.join(ART, folder, name + ".png"), os.path.join(ART, folder, ref),
                       DREAM_COMICS if what is None else STYLE + what))
    out.append(Job("comics", "genre", os.path.join(ART, "backdrops", "comics.png"),
                   os.path.join(ROOT, "app", "src", "main", "assets", "backdrops", "classic.jpg"), BACKDROP))
    for name, what in ROOM.items():
        out.append(Job(name, "room", os.path.join(ART, "room", name + ".png"), os.path.join(ART, "room", "armchair.png"), STYLE + PIECE + what))
    for name, (what, day, night) in DENS.items():
        for t, light in (("day", day), ("night", night)):
            out.append(Job(f"room_{name}_{t}", "room", os.path.join(ART, "room", f"room_{name}_{t}.png"), os.path.join(ART, "room", f"room_{t}.png"),
                           "Cosy pixel art in exactly the style of the attached reference picture. " + DEN + what + " " + light))
    for name, what in SHELF.items():
        out.append(Job(name, "shelf", os.path.join(ART, "shelf", name + ".png"), os.path.join(ART, "room", "candles.png"),
                       STYLE + SHELF_PIECE + what))
    for name, what in GARLANDS.items():
        out.append(Job(name, "garlands", os.path.join(ART, "garlands", name + ".png"),
                       os.path.join(ROOT, "app", "src", "main", "res", "drawable-nodpi", "shelf_honey.jpg"),
                       GARLAND_STYLE + GARLAND + what))
    for name, what in WALLS.items():
        out.append(Job(name, "walls", os.path.join(ART, "walls", name + ".png"),
                       os.path.join(ROOT, "app", "src", "main", "res", "drawable-nodpi", "shelf_honey.jpg"), WALL + what))
    for name, what in WOODS.items():
        out.append(Job(name, "woods", os.path.join(ART, "woods", name + ".png"), os.path.join(ART, "studio", "classics.png"),
                       WOOD_STYLE + WOOD + what))
    sheets = [BADGES[i:i + PER_SHEET] for i in range(0, len(BADGES), PER_SHEET)]
    for n, sheet in enumerate(sheets, start=1):
        head = BADGE if len(sheet) == PER_SHEET else BADGE_LAST
        things = "; ".join(f"{i}) {what}" for i, (_, what) in enumerate(sheet, start=1)) + "."
        out.append(Job(f"badges_{n:02d}", "badges", os.path.join(ART, "badges", f"badges_{n:02d}.png"), os.path.join(ART, "finds", "find_compass.png"),
                       STYLE + head + things))
    return out


def pictures():
    return set(glob.glob(os.path.join(MADE, "**", "*.png"), recursive=True))


def draw(job):
    """Asks Codex for the picture of [job] and copies it to its place in art/. True when it came."""
    # On Windows npm leaves an extensionless shell shim next to codex.cmd: only the .cmd can be started.
    codex = (shutil.which("codex.cmd") if os.name == "nt" else None) or shutil.which("codex")
    if codex is None:
        sys.exit("codex is not on the PATH")
    before = pictures()
    started = time.time()
    ask = ("Use your image generation tool to draw exactly one picture, as described below, and stop. Do not run "
           "commands, do not write files, do not ask anything.\n\n" + job.prompt)
    cmd = [codex, "exec", "-s", "read-only", "--enable", "image_generation", "-i", job.ref]
    try:
        r = subprocess.run(cmd, input=ask, text=True, encoding="utf-8", errors="replace", capture_output=True, cwd=ROOT, timeout=1200)
    except subprocess.TimeoutExpired:
        print("  took too long, given up")
        return False
    log = (r.stdout or "") + (r.stderr or "")
    new = [p for p in pictures() - before if os.path.getmtime(p) >= started - 2]
    # Its own session's pictures first, in case something else is drawing at the same time.
    session = re.search(r"session id:\s*([0-9a-f-]{20,})", log)
    mine = [p for p in new if session and session.group(1) in p] or new
    if not mine:
        print("  no picture came:", (log.strip().splitlines() or ["(nothing said)"])[-1][:200])
        return False
    os.makedirs(os.path.dirname(job.target), exist_ok=True)
    shutil.copyfile(max(mine, key=os.path.getmtime), job.target)
    print("  ->", os.path.relpath(job.target, ROOT))
    return True


def main():
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    again, dry = "--again" in sys.argv, "--dry" in sys.argv
    all_jobs = jobs()
    if not args:
        for group in ("familiars", "eggs", "room", "shelf", "badges", "garlands", "woods", "walls", "genre"):
            mine = [j for j in all_jobs if j.group == group]
            missing = [j.name for j in mine if not os.path.exists(j.target)]
            print(f"{group}: {len(mine) - len(missing)} of {len(mine)} drawn" + (", missing: " + ", ".join(missing) if missing else ""))
        return
    wanted = [j for j in all_jobs if "all" in args or j.group in args or j.name in args]
    unknown = [a for a in args if a != "all" and not any(a in (j.group, j.name) for j in all_jobs)]
    if unknown:
        sys.exit("no such picture or group: " + ", ".join(unknown))
    todo = [j for j in wanted if again or dry or not os.path.exists(j.target)]
    if not todo:
        print("nothing to draw: all of it is there (--again draws over)")
    failed = []
    for i, job in enumerate(todo, start=1):
        print(f"[{i}/{len(todo)}] {job.name}")
        if dry:
            print(job.prompt, "\n  reference:", os.path.relpath(job.ref, ROOT), "\n")
        elif not draw(job):
            failed.append(job.name)
    if dry or "--no-cut" in sys.argv:
        return
    # Cut whatever is there for the app.
    groups = {j.group for j in todo}
    if groups & {"familiars", "eggs"}:
        subprocess.run([sys.executable, os.path.join(ROOT, "tools", "familiars.py")], cwd=ROOT, check=False)
    if groups & {"room", "shelf", "badges"}:
        subprocess.run([sys.executable, os.path.join(ROOT, "tools", "scenery.py")], cwd=ROOT, check=False)
    if failed:
        sys.exit("not drawn: " + ", ".join(failed) + " (run again to retry)")


if __name__ == "__main__":
    main()
