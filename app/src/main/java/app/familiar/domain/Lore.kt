package app.familiar.domain

/** What a book is about. Each one the kitsune tastes grows her a tail of its colour. */
enum class Genre(val argb: Long, val mood: Mood) {
    FANTASY(0xFF8E6BD8, Mood.SPARKLE),
    SCIFI(0xFF3FB0C9, Mood.STARS),
    MYSTERY(0xFF4F6C9E, Mood.SUSPICIOUS),
    HORROR(0xFFB8394A, Mood.SCARED),
    ROMANCE(0xFFE2789C, Mood.HEARTS),
    ADVENTURE(0xFFE08A3C, Mood.SPARKLE),
    CLASSIC(0xFFC9A04A, Mood.NONE),
    HISTORY(0xFFA4673E, Mood.NONE),
    NONFICTION(0xFF4E9A69, Mood.NONE),
    POETRY(0xFFC27FD0, Mood.HEARTS),
    /** Comics, manga and other books in pictures (#150). */
    COMICS(0xFFF0B429, Mood.STARS),
    OTHER(0xFF8C8577, Mood.NONE);

    companion object {
        fun of(name: String): Genre = entries.firstOrNull { it.name == name } ?: OTHER

        /** Genres that grow a tail, nine of them at most. «Other» and own genres standing alone grow one too, a grey one, and it
         *  is the first to give way when more are read (#137). */
        val tails = entries.toList()

        private val DRAWN = Regex("комикс|манг|манхв|маньхуа|графич|comic|manga|manhwa|manhua|graphic novel|bande dess", RegexOption.IGNORE_CASE)

        /** Told in pictures: of the genre of comics, or of a genre the reader made for them before there was one (#150). */
        fun comics(genre: String, sub: String): Boolean = genre == COMICS.name || DRAWN.containsMatchIn(sub)
    }
}

/** How the familiar looks after the last book: hiding after horror, blushing after romance. */
enum class Mood { NONE, SPARKLE, STARS, SUSPICIOUS, SCARED, HEARTS }

/** The familiars of the den. The first three can hatch at the start; the rest are found by reading. */
enum class Species(val starter: Boolean) {
    MIMIC(true), KITSUNE(true), SLIME(true),
    DRAGON(false), PHOENIX(false), GRIFFIN(false), OWLBEAR(false), MOTH(false),
    TANUKI(false), SPROUT(false), GHOST(false), WYRM(false),
    CHIMERA(false), MAGPIE(false),
    HYDRA(false), BAYUN(false), SNAIL(false), SALAMANDER(false), AUTOMATON(false),
    PIXIE(false), RAVEN(false), SPHINX(false), OWLET(false),
    WISP(false), LOVEBIRDS(false), FERRET(false), KRAKEN(false), HARE(false), SLOTH(false),
    TOAD(false), MOUSE(false), RACCOON(false), MYNA(false), YETI(false), TORTOISE(false),
    CHAMELEON(false), SPIDER(false), BUMBLEBEE(false), BOWERBIRD(false), WEREWOLF(false), BAT(false),
    JUMPER(false);

    companion object {
        fun of(name: String): Species = entries.firstOrNull { it.name == name } ?: MIMIC
    }
}

/** Growth by mana eaten. An egg hatches after its first twenty pages. */
enum class Stage(val from: Int) {
    EGG(0), BABY(20), YOUNG(300), ADULT(1200), ANCIENT(4000);

    val next: Stage? get() = entries.getOrNull(ordinal + 1)

    companion object {
        fun of(mana: Int): Stage = entries.last { mana >= it.from }

        /** 0..1 on the way to the next stage; past ancient, on the way to the next age (#132). */
        fun progress(mana: Int): Float {
            val s = of(mana)
            val n = s.next ?: return Ages.progress(mana)
            return ((mana - s.from).toFloat() / (n.from - s.from)).coerceIn(0f, 1f)
        }
    }
}

/**
 * Past ancient the growth never stops (#132): every [STEP] mana a new age – II, III, IV… – shown as a light over
 * its head in its form's colour, one more with each age.
 */
object Ages {
    const val STEP = 4000

    /** 0 before ancient; 1 for the first ancient age, 2 for the second… */
    fun of(mana: Int): Int = if (mana < Stage.ANCIENT.from) 0 else 1 + (mana - Stage.ANCIENT.from) / STEP

    /** The mana at which the next age comes. */
    fun next(mana: Int): Int = Stage.ANCIENT.from + of(mana) * STEP

    fun progress(mana: Int): Float = if (mana < Stage.ANCIENT.from) 0f else ((mana - Stage.ANCIENT.from) % STEP) / STEP.toFloat()

    private val numerals = listOf(1000 to "M", 900 to "CM", 500 to "D", 400 to "CD", 100 to "C", 90 to "XC", 50 to "L", 40 to "XL", 10 to "X", 9 to "IX", 5 to "V", 4 to "IV", 1 to "I")
    fun roman(n: Int): String {
        var k = n; val b = StringBuilder()
        for ((v, s) in numerals) while (k >= v) { b.append(s); k -= v }
        return b.toString()
    }
}

/** A familiar's character, given when the egg is taken. It colours what it says and a habit or two. */
enum class Trait {
    /** Falls asleep an hour earlier and dozes on your lap sooner. */
    SLEEPY,
    /** Chews longer at the feast and always asks for more. */
    GLUTTON,
    /** Brings back a find more often. */
    CURIOUS,
    /** Wants a longer stroke before it purrs. */
    GRUMPY,
    /** Hops twice when tapped. */
    PLAYFUL,
    /** Never trembles after horror. */
    BRAVE;

    companion object {
        /** The stored trait, or one picked by the day it joined for familiars from before traits. */
        fun of(name: String, joined: Long): Trait = entries.firstOrNull { it.name == name } ?: entries[Math.floorMod((joined / 1000).toInt() * 31 + 7, entries.size)]
    }
}

/**
 * The form a familiar takes when it grows up, after the kind of books it was fed on. It is chosen when the familiar
 * becomes grown; later, when other books have fed it for long (#132), it is reborn in the form they lean to.
 */
enum class Form(val argb: Long, vararg val genres: Genre) {
    /** Not chosen yet, or nothing was read. */
    NONE(0xFF8C8577),
    ASTRAL(0xFF5C6CE0, Genre.FANTASY, Genre.SCIFI),
    SHADOW(0xFF5B3F86, Genre.MYSTERY, Genre.HORROR),
    BLOOM(0xFFE47FA6, Genre.ROMANCE, Genre.POETRY),
    SAGE(0xFFC9A04A, Genre.CLASSIC, Genre.HISTORY, Genre.NONFICTION),
    WILD(0xFF5FA85A, Genre.ADVENTURE, Genre.COMICS, Genre.OTHER);

    companion object {
        fun of(name: String): Form = entries.firstOrNull { it.name == name } ?: NONE
        fun of(g: Genre): Form = entries.first { g in it.genres }

        /** Share of each form in what a familiar ate: genre of each sitting's book, weighed by its mana. */
        fun leaning(meals: List<Pair<Genre, Int>>): Map<Form, Float> {
            val total = meals.sumOf { it.second }.takeIf { it > 0 } ?: return emptyMap()
            return meals.groupBy { of(it.first) }.mapValues { (_, l) -> l.sumOf { it.second } / total.toFloat() }
        }

        /** How much reading the change of form looks back on: the newest meals worth this much mana. */
        const val RECENT = 1500

        /**
         * The form a grown familiar turns into, or null if it keeps [current]: over the last [RECENT] mana
         * ([meals] oldest first) another form leads with more than half, and the current one got a fifth at most.
         */
        fun drift(current: Form, meals: List<Pair<Genre, Int>>): Form? {
            if (current == NONE) return null
            val recent = ArrayList<Pair<Genre, Int>>()
            var sum = 0
            for (m in meals.asReversed()) { if (sum >= RECENT) break; recent += m; sum += m.second }
            if (sum < RECENT) return null
            val lean = leaning(recent)
            val top = lean.entries.maxByOrNull { it.value } ?: return null
            return if (top.key != current && top.key != NONE && top.value > 0.5f && (lean[current] ?: 0f) <= 0.2f) top.key else null
        }

        /** The leading form; ties go to the one listed first. */
        /**
         * Familiars that have been reborn in another form at least once (#132): each has had two forms or more, by the
         * forms the den has celebrated for it ("<petId>:FORM:<form>" in [seen]) and the one it wears now.
         */
        fun reborn(pets: List<app.familiar.data.Pet>, seen: Set<String>): Int = pets.count { p ->
            val had = seen.filter { it.startsWith("${p.id}:FORM:") }.map { it.substringAfterLast(':') }.filter { it.isNotBlank() && it != NONE.name }.toSet()
            (had + listOfNotNull(p.form.takeIf { it.isNotBlank() && it != NONE.name })).size >= 2
        }

        fun choose(meals: List<Pair<Genre, Int>>): Form =
            leaning(meals).entries.sortedWith(compareByDescending<Map.Entry<Form, Float>> { it.value }.thenBy { it.key.ordinal }).firstOrNull()?.key ?: NONE
    }
}
