package app.familiar.domain

import app.familiar.data.Book
import app.familiar.data.Pet
import app.familiar.data.Quote
import app.familiar.data.Reading
import app.familiar.data.Shelf
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlin.random.Random

/** A sitting started late in the evening or deep in the night. */
fun isNight(start: Long, zone: ZoneId): Boolean {
    val h = Instant.ofEpochMilli(start).atZone(zone).hour
    return h >= 22 || h < 5
}

/** A sitting started early in the morning, before ten. */
fun isMorning(start: Long, zone: ZoneId): Boolean = Instant.ofEpochMilli(start).atZone(zone).hour in 5..9

/** Begun at dusk, between six and ten in the evening: after the sprout's mornings and before the moth's nights. */
fun isDusk(start: Long, zone: ZoneId): Boolean = Instant.ofEpochMilli(start).atZone(zone).hour in 18..21

/** Everything derived from the shelf, the sittings and the den at one moment. */
class Stats(
    val books: List<Book>,
    val readings: List<Reading>,
    val pets: List<Pet>,
    val now: Long,
    val zone: ZoneId,
    val dailyGoal: Int,
    /** Quiet days a guardian candle burned for: they keep the chain like days of reading. */
    val guarded: Set<LocalDate> = emptySet(),
    /** Lines copied out of books: the raven's feathers. */
    val quotes: List<Quote> = emptyList(),
    /** Guests welcomed to the den so far: the owlet's stamps. */
    val visits: Int = 0,
    /** The reader's own notes on books: the mouse's chronicle. */
    val notes: List<Quote> = emptyList(),
    /** The people of the books (#146): the chameleon's parts. */
    val characters: List<app.familiar.data.Person> = emptyList(),
    /** How they stand to each other: the spider's threads. */
    val bonds: List<app.familiar.data.Bond> = emptyList(),
    /** Figurines and pictures of the reader's own standing on the shelf: the bowerbird's treasures. */
    val figurines: Int = 0,
    /** Familiars reborn in another form at least once ([Form.reborn]): the werewolf's moons. */
    val reborn: Int = 0,
) {
    val today: LocalDate = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    private fun day(t: Long): LocalDate = Instant.ofEpochMilli(t).atZone(zone).toLocalDate()

    val readDays: Set<LocalDate> = readings.filter { it.counts }.flatMap { it.chainDays(zone) }.toSet()
    val todayPages: Int = readings.filter { day(it.end) == today }.sumOf { it.amount }
    val fed: Float = if (dailyGoal <= 0) 1f else (todayPages.toFloat() / dailyGoal).coerceIn(0f, 1f)

    /** Days that keep the chain: read, or kept by a guardian candle. */
    private val chain: Set<LocalDate> = readDays + guarded

    /** Days in a row with reading, counting today or (if not yet) up to yesterday. */
    val streak: Int = run {
        var d = if (today in chain) today else today.minusDays(1)
        var n = 0
        while (d in chain) { n++; d = d.minusDays(1) }
        n
    }
    val bestStreak: Int = longestRun(chain)

    /** The last sitting, or the end of a day a candle burned for, whichever is later. */
    val lastRead: Long? = listOfNotNull(
        readings.filter { it.counts }.maxOfOrNull { it.end },
        guarded.maxOrNull()?.plusDays(1)?.atStartOfDay(zone)?.toInstant()?.toEpochMilli()?.minus(1),
    ).maxOrNull()

    /**
     * The spell of forgetting: nothing for two days and the familiar starts turning to stone,
     * a statue after a week. A new familiar (no sittings yet) is spared.
     */
    val stone: Float = lastRead?.let { ((now - it) / 3_600_000f - 48f) / 120f }?.coerceIn(0f, 1f) ?: 0f

    val finished: List<Book> = books.filter { it.shelfOf == Shelf.DONE }.sortedBy { it.finished ?: it.added }
    val genresFinished: Set<Genre> = finished.map { Genre.of(it.genre) }.toSet()
    val tails: Int = genresFinished.size.coerceIn(1, 9)
    val nights: Int = readings.count { it.counts && isNight(it.start, zone) }
    val mornings: Int = readings.count { it.counts && isMorning(it.start, zone) }
    val listens: Int = readings.count { it.counts && it.listened }
    val longSits: Int = readings.count { it.timed && it.minutes >= Unlocks.WYRM_MINUTES }
    /** Horror and mystery books finished: the ghost's lanterns. */
    val spooky: Int = finished.count { it.genre == Genre.HORROR.name || it.genre == Genre.MYSTERY.name }
    /** Own genres and subgenres with a book finished in them: the chimera's patches. */
    val ownFinished: List<OwnGenre> = finished.mapNotNull { OwnGenre.of(it) }.distinct()
    /** The most subgenres finished inside one built-in genre: the magpie's nest. */
    val deepest: Int = ownFinished.filter { !it.standalone }.groupBy { it.parent }.maxOfOrNull { it.value.size } ?: 0
    /** The most volumes finished in one cycle: the hydra's heads. */
    val volumes: Int = finished.filter { it.series.isNotBlank() }.groupBy { it.series.trim().lowercase() }.maxOfOrNull { it.value.size } ?: 0
    /** Books read again and finished again: the cat's tales. */
    val rereads: Int = finished.sumOf { it.reread }
    /** Sittings with the phone lying face down for ten minutes or more: the snail's quiet. */
    val quiet: Int = readings.count { it.stillSec >= Unlocks.SNAIL_SECONDS }
    /** Sittings by the sound of the fire: the salamander's embers. */
    val fires: Int = readings.count { it.counts && it.ambience == "FIRE" }
    val scifi: Int = finished.count { it.genre == Genre.SCIFI.name }
    val classics: Int = finished.count { it.genre == Genre.CLASSIC.name }
    /** Poems and little books finished: the pixie's petals. */
    val little: Int = finished.count { Unlocks.little(it.genre, it.pages, it.audio) }
    val totalPages: Int = readings.sumOf { it.pages }
    val totalMinutes: Int = readings.filter { it.timed }.sumOf { it.minutes }
    val items: List<String> = readings.filter { it.item.isNotBlank() }.sortedByDescending { it.end }.map { it.item }

    val fantasy: Int = finished.count { it.genre == Genre.FANTASY.name }
    val romance: Int = finished.count { it.genre == Genre.ROMANCE.name }
    val mysteries: Int = finished.count { it.genre == Genre.MYSTERY.name }
    val adventures: Int = finished.count { it.genre == Genre.ADVENTURE.name }
    val comics: Int = finished.count { Genre.comics(it.genre, it.sub) }

    /** Books of a hundred pages or more read from the first sitting to the last in one day: the hare's sprints. */
    val sprints: Int = run {
        val byBook = readings.filter { it.counts }.groupBy { it.bookId }
        finished.count { b ->
            val l = byBook[b.id].orEmpty()
            !b.audio && b.pages >= Unlocks.HARE_PAGES && l.isNotEmpty() && day(l.minOf { it.start }) == day(l.maxOf { it.end })
        }
    }

    /** The most weekends in a row with reading on the Saturday or the Sunday: the sloth's lazy days. */
    val weekends: Int = run {
        val saturdays = readDays.mapNotNull { d ->
            when (d.dayOfWeek) {
                java.time.DayOfWeek.SATURDAY -> d
                java.time.DayOfWeek.SUNDAY -> d.minusDays(1)
                else -> null
            }
        }.toSet()
        var best = 0
        for (d in saturdays) {
            if (d.minusWeeks(1) in saturdays) continue
            var n = 0
            var x = d
            while (x in saturdays) { n++; x = x.plusWeeks(1) }
            best = maxOf(best, n)
        }
        best
    }

    /** Books the lottery picked, read to the end: the toad's prophecies come true. */
    val drawnDone: Int = finished.count { it.drawn }
    /** Books put down for a while or for good: what the raccoon rummages through. */
    val dropped: Int = books.count { it.shelfOf == Shelf.PAUSED || it.shelfOf == Shelf.ABANDONED }
    /** Books finished in another language: the myna's words. */
    val foreignDone: Int = finished.count { it.foreign }
    /** Days of reading in December, any year: the yeti's snowflakes. */
    val decemberDays: Int = readDays.count { it.monthValue == 12 }
    /** Days since the first familiar came or the first sitting, whichever was earlier: the tortoise counts them. */
    val daysWithUs: Int = listOfNotNull(pets.minOfOrNull { it.joined }, readings.minOfOrNull { it.start }).minOrNull()
        ?.let { java.time.temporal.ChronoUnit.DAYS.between(day(it), today).toInt() } ?: 0

    /** The most bonds drawn between the people of one book. */
    val mostBonds: Int = bonds.groupBy { it.bookId }.maxOfOrNull { it.value.size } ?: 0
    /** Lines starred as favourites: the bumblebee's honey. */
    val favourites: Int = quotes.count { it.fav && !it.note }
    /** Sittings begun at dusk: the bat's evenings. */
    val dusks: Int = readings.count { it.counts && isDusk(it.start, zone) }

    /** A sitting after five or more quiet days: the phoenix rises from that. */
    val cameBack: Boolean = readings.filter { it.counts }.sortedBy { it.start }.zipWithNext().any { (a, b) -> b.start - a.end >= 5 * 86_400_000L }

    val active: Pet? = pets.firstOrNull { it.active } ?: pets.firstOrNull()
    val activeSpecies: Species? = active?.let { Species.of(it.species) }
    val stage: Stage = Stage.of(active?.mana ?: 0)

    /** The last book read colours the mood for twelve hours. */
    val mood: Mood = readings.maxByOrNull { it.end }?.takeIf { now - it.end < 12 * 3_600_000L }
        ?.let { r -> books.firstOrNull { it.id == r.bookId } }?.let { Genre.of(it.genre).mood } ?: Mood.NONE

    val unlocked: Set<Species> = Unlocks.unlocked(this)
}

fun longestRun(days: Set<LocalDate>): Int {
    var best = 0
    for (d in days) {
        if (d.minusDays(1) in days) continue
        var n = 0
        var x = d
        while (x in days) { n++; x = x.plusDays(1) }
        best = maxOf(best, n)
    }
    return best
}

/** How each familiar is found. */
object Unlocks {
    const val DRAGON_PAGES = 400
    const val MOTH_NIGHTS = 5
    const val GRIFFIN_STREAK = 7
    const val STARTERS_BOOKS = 2
    const val TANUKI_LISTENS = 5
    const val SPROUT_MORNINGS = 5
    const val WYRM_SITS = 3
    const val WYRM_MINUTES = 45
    const val CHIMERA_GENRES = 3
    const val MAGPIE_SUBS = 2
    const val HYDRA_VOLUMES = 3
    const val SNAIL_SITS = 5
    const val SNAIL_SECONDS = 600
    const val SALAMANDER_FIRES = 10
    const val AUTOMATON_BOOKS = 2
    const val PIXIE_BOOKS = 3
    const val PIXIE_PAGES = 150
    const val RAVEN_QUOTES = 5
    const val SPHINX_BOOKS = 2
    /** Books of its own genre the wisp, the lovebirds, the ferret and the kraken each wait for. */
    const val GENRE_BOOKS = 3
    const val HARE_PAGES = 100
    /** Pages in one sitting the hare loves. */
    const val HARE_SPRINT = 50
    const val SLOTH_WEEKENDS = 4
    const val MOUSE_NOTES = 5
    const val RACCOON_BOOKS = 3
    const val YETI_DAYS = 7
    const val TORTOISE_DAYS = 365
    /** A book that has waited on the shelf this long is the tortoise's favourite. */
    const val TORTOISE_WAIT_DAYS = 365
    /** The six of 1.26, for what came in 1.24 and 1.25. */
    const val CHAMELEON_PEOPLE = 10
    const val SPIDER_BONDS = 7
    const val BUMBLEBEE_LINES = 3
    const val BOWERBIRD_THINGS = 3
    const val BAT_DUSKS = 5
    /** The hero of 1.28 (#150). */
    const val JUMPER_COMICS = 1

    /** A poem, or a book on paper or screen shorter than [PIXIE_PAGES] pages. */
    fun little(genre: String, pages: Int, audio: Boolean): Boolean = genre == Genre.POETRY.name || (!audio && pages in 1 until PIXIE_PAGES)

    fun unlocked(s: Stats): Set<Species> {
        val out = s.pets.map { Species.of(it.species) }.toMutableSet()
        if (s.finished.size >= STARTERS_BOOKS) out += Species.entries.filter { it.starter }
        if (s.finished.any { it.pages >= DRAGON_PAGES }) out += Species.DRAGON
        if (s.nights >= MOTH_NIGHTS) out += Species.MOTH
        if (s.cameBack) out += Species.PHOENIX
        if (s.bestStreak >= GRIFFIN_STREAK) out += Species.GRIFFIN
        if (s.finished.any { it.genre == Genre.NONFICTION.name || it.genre == Genre.HISTORY.name }) out += Species.OWLBEAR
        if (s.listens >= TANUKI_LISTENS) out += Species.TANUKI
        if (s.mornings >= SPROUT_MORNINGS) out += Species.SPROUT
        if (s.spooky >= 1) out += Species.GHOST
        if (s.longSits >= WYRM_SITS) out += Species.WYRM
        if (s.ownFinished.size >= CHIMERA_GENRES) out += Species.CHIMERA
        if (s.deepest >= MAGPIE_SUBS) out += Species.MAGPIE
        if (s.volumes >= HYDRA_VOLUMES) out += Species.HYDRA
        if (s.rereads >= 1) out += Species.BAYUN
        if (s.quiet >= SNAIL_SITS) out += Species.SNAIL
        if (s.fires >= SALAMANDER_FIRES) out += Species.SALAMANDER
        if (s.scifi >= AUTOMATON_BOOKS) out += Species.AUTOMATON
        if (s.little >= PIXIE_BOOKS) out += Species.PIXIE
        if (s.quotes.size >= RAVEN_QUOTES) out += Species.RAVEN
        if (s.classics >= SPHINX_BOOKS) out += Species.SPHINX
        if (s.visits >= 1) out += Species.OWLET
        if (s.fantasy >= GENRE_BOOKS) out += Species.WISP
        if (s.romance >= GENRE_BOOKS) out += Species.LOVEBIRDS
        if (s.mysteries >= GENRE_BOOKS) out += Species.FERRET
        if (s.adventures >= GENRE_BOOKS) out += Species.KRAKEN
        if (s.sprints >= 1) out += Species.HARE
        if (s.weekends >= SLOTH_WEEKENDS) out += Species.SLOTH
        if (s.drawnDone >= 1) out += Species.TOAD
        if (s.notes.size >= MOUSE_NOTES) out += Species.MOUSE
        if (s.dropped >= RACCOON_BOOKS) out += Species.RACCOON
        if (s.foreignDone >= 1) out += Species.MYNA
        if (s.decemberDays >= YETI_DAYS) out += Species.YETI
        if (s.daysWithUs >= TORTOISE_DAYS) out += Species.TORTOISE
        if (s.characters.size >= CHAMELEON_PEOPLE) out += Species.CHAMELEON
        if (s.mostBonds >= SPIDER_BONDS) out += Species.SPIDER
        if (s.favourites >= BUMBLEBEE_LINES) out += Species.BUMBLEBEE
        if (s.figurines >= BOWERBIRD_THINGS) out += Species.BOWERBIRD
        if (s.reborn >= 1) out += Species.WEREWOLF
        if (s.dusks >= BAT_DUSKS) out += Species.BAT
        if (s.comics >= JUMPER_COMICS) out += Species.JUMPER
        return out
    }

    /** How far along the way to [sp]: current and target. */
    fun progress(sp: Species, s: Stats): Pair<Int, Int> = when (sp) {
        Species.DRAGON -> (s.books.filter { it.shelfOf != Shelf.WANT }.maxOfOrNull { it.page } ?: 0).coerceAtMost(DRAGON_PAGES) to DRAGON_PAGES
        Species.MOTH -> s.nights.coerceAtMost(MOTH_NIGHTS) to MOTH_NIGHTS
        Species.PHOENIX -> (if (s.cameBack) 1 else 0) to 1
        Species.GRIFFIN -> s.bestStreak.coerceAtMost(GRIFFIN_STREAK) to GRIFFIN_STREAK
        Species.OWLBEAR -> s.finished.count { it.genre == Genre.NONFICTION.name || it.genre == Genre.HISTORY.name }.coerceAtMost(1) to 1
        Species.TANUKI -> s.listens.coerceAtMost(TANUKI_LISTENS) to TANUKI_LISTENS
        Species.SPROUT -> s.mornings.coerceAtMost(SPROUT_MORNINGS) to SPROUT_MORNINGS
        Species.GHOST -> s.spooky.coerceAtMost(1) to 1
        Species.WYRM -> s.longSits.coerceAtMost(WYRM_SITS) to WYRM_SITS
        Species.CHIMERA -> s.ownFinished.size.coerceAtMost(CHIMERA_GENRES) to CHIMERA_GENRES
        Species.MAGPIE -> s.deepest.coerceAtMost(MAGPIE_SUBS) to MAGPIE_SUBS
        Species.HYDRA -> s.volumes.coerceAtMost(HYDRA_VOLUMES) to HYDRA_VOLUMES
        Species.BAYUN -> s.rereads.coerceAtMost(1) to 1
        Species.SNAIL -> s.quiet.coerceAtMost(SNAIL_SITS) to SNAIL_SITS
        Species.SALAMANDER -> s.fires.coerceAtMost(SALAMANDER_FIRES) to SALAMANDER_FIRES
        Species.AUTOMATON -> s.scifi.coerceAtMost(AUTOMATON_BOOKS) to AUTOMATON_BOOKS
        Species.PIXIE -> s.little.coerceAtMost(PIXIE_BOOKS) to PIXIE_BOOKS
        Species.RAVEN -> s.quotes.size.coerceAtMost(RAVEN_QUOTES) to RAVEN_QUOTES
        Species.SPHINX -> s.classics.coerceAtMost(SPHINX_BOOKS) to SPHINX_BOOKS
        Species.OWLET -> s.visits.coerceAtMost(1) to 1
        Species.WISP -> s.fantasy.coerceAtMost(GENRE_BOOKS) to GENRE_BOOKS
        Species.LOVEBIRDS -> s.romance.coerceAtMost(GENRE_BOOKS) to GENRE_BOOKS
        Species.FERRET -> s.mysteries.coerceAtMost(GENRE_BOOKS) to GENRE_BOOKS
        Species.KRAKEN -> s.adventures.coerceAtMost(GENRE_BOOKS) to GENRE_BOOKS
        Species.HARE -> s.sprints.coerceAtMost(1) to 1
        Species.SLOTH -> s.weekends.coerceAtMost(SLOTH_WEEKENDS) to SLOTH_WEEKENDS
        Species.TOAD -> s.drawnDone.coerceAtMost(1) to 1
        Species.MOUSE -> s.notes.size.coerceAtMost(MOUSE_NOTES) to MOUSE_NOTES
        Species.RACCOON -> s.dropped.coerceAtMost(RACCOON_BOOKS) to RACCOON_BOOKS
        Species.MYNA -> s.foreignDone.coerceAtMost(1) to 1
        Species.YETI -> s.decemberDays.coerceAtMost(YETI_DAYS) to YETI_DAYS
        Species.TORTOISE -> s.daysWithUs.coerceAtMost(TORTOISE_DAYS) to TORTOISE_DAYS
        Species.CHAMELEON -> s.characters.size.coerceAtMost(CHAMELEON_PEOPLE) to CHAMELEON_PEOPLE
        Species.SPIDER -> s.mostBonds.coerceAtMost(SPIDER_BONDS) to SPIDER_BONDS
        Species.BUMBLEBEE -> s.favourites.coerceAtMost(BUMBLEBEE_LINES) to BUMBLEBEE_LINES
        Species.BOWERBIRD -> s.figurines.coerceAtMost(BOWERBIRD_THINGS) to BOWERBIRD_THINGS
        Species.WEREWOLF -> s.reborn.coerceAtMost(1) to 1
        Species.BAT -> s.dusks.coerceAtMost(BAT_DUSKS) to BAT_DUSKS
        Species.JUMPER -> s.comics.coerceAtMost(JUMPER_COMICS) to JUMPER_COMICS
        else -> s.finished.size.coerceAtMost(STARTERS_BOOKS) to STARTERS_BOOKS
    }
}

enum class Part { PAGES, TIME, LISTEN, RITUAL, STILL, FAVOURITE, BOOK_DONE, ITEM, SNIFF }

class Feast(val parts: List<Pair<Part, Int>>) {
    val total: Int get() = parts.sumOf { it.second }.coerceAtLeast(0)
    val sniffed: Boolean get() = parts.any { it.first == Part.SNIFF }
}

/** What a sitting is worth to the familiar that eats it. */
object Mana {
    const val BOOK_DONE = 50
    const val MIMIC_FEAST = 100
    const val SLIME_ITEM = 15
    const val QUEST = 100

    /** Faster than this many pages a minute is more than a person reads; the rest counts half. */
    const val MAX_PACE = 2.5f

    /** An e-reader's page is a screen, often a third of a printed one. */
    const val MAX_PACE_EBOOK = 8f

    /** A reader's own usual pace is believed with this much to spare. */
    const val OWN_PACE_SPARE = 1.5f

    /** ...but never past this many times the plain limit. */
    const val OWN_PACE_CAP = 3f

    /** Sittings of the same kind it takes to learn a reader's pace. */
    const val OWN_PACE_SITTINGS = 3

    /**
     * The reader's usual pace in pages a minute, from their past timed sittings with pages
     * (pages and minutes of each), or 0 while there are too few to tell. The median, so one odd sitting doesn't sway it.
     */
    fun ownPace(sittings: List<Pair<Int, Int>>): Float {
        val paces = sittings.filter { (p, m) -> p > 0 && m >= 5 }.map { (p, m) -> p.toFloat() / m }.sorted()
        if (paces.size < OWN_PACE_SITTINGS) return 0f
        return paces[paces.size / 2]
    }

    /** Minutes counted for a ritual without a page, at most. */
    const val MAX_MINUTES = 180

    class Sitting(
        val pages: Int,
        val timed: Boolean,
        val minutes: Int,
        val stillFraction: Float,
        val night: Boolean,
        val genre: Genre,
        /** Genre of the book read before this one, or null. */
        val previousGenre: Genre?,
        val bookPages: Int,
        /** The streak including this sitting. */
        val streak: Int,
        /** Whole days since the sitting before, or 0. */
        val gapDays: Int,
        val finishedBook: Boolean,
        val item: String,
        val listened: Boolean = false,
        /** Started before ten in the morning. */
        val morning: Boolean = false,
        /** The book is in one of the reader's own genres or subgenres. */
        val own: Boolean = false,
        /** Read as an e-book, whose pages are shorter. */
        val ebook: Boolean = false,
        /** The book is a volume of a cycle. */
        val series: Boolean = false,
        /** The book is being read again. */
        val reread: Boolean = false,
        /** Read by the sound of the fire. */
        val fire: Boolean = false,
        /** A line has been copied out of this book. */
        val quoted: Boolean = false,
        /** A friend's familiar is staying in the den. */
        val guest: Boolean = false,
        /** An audiobook, whose length is in minutes. */
        val audio: Boolean = false,
        /** The reader's usual pace with books of this kind, pages a minute ([ownPace]), or 0. */
        val pace: Float = 0f,
        /** A book read in a flash (a comic, manga, poems): no pace is too fast for it (#83). */
        val quick: Boolean = false,
        /** On a Saturday or a Sunday. */
        val weekend: Boolean = false,
        /** The book was picked by the lottery. */
        val drawn: Boolean = false,
        /** The reader has written a note on this book. */
        val noted: Boolean = false,
        /** A different book from the one read last time. */
        val otherBook: Boolean = false,
        /** The book is in another language. */
        val foreign: Boolean = false,
        /** In December, January or February. */
        val winter: Boolean = false,
        /** The book waited on the shelf a year or more before this. */
        val aged: Boolean = false,
        /** The book has people written down in its «Characters». */
        val cast: Boolean = false,
        /** ...and bonds drawn between them. */
        val bonded: Boolean = false,
        /** A line of this book is starred as a favourite. */
        val favLine: Boolean = false,
        /** The book stands on one of the reader's own shelves. */
        val shelved: Boolean = false,
        /** Begun at dusk ([isDusk]). */
        val dusk: Boolean = false,
        /** The book is of another form than the familiar's own (or the one it leans to, before it has one). */
        val otherForm: Boolean = false,
        /** The book is a comic or manga ([Genre.comics]). */
        val comics: Boolean = false,
    )

    private fun loves(sp: Species, s: Sitting): Boolean = when (sp) {
        Species.KITSUNE -> s.previousGenre != null && s.previousGenre != s.genre
        Species.DRAGON -> s.bookPages >= Unlocks.DRAGON_PAGES
        Species.PHOENIX -> s.gapDays >= 3
        Species.GRIFFIN -> s.streak >= 3
        Species.OWLBEAR -> s.genre == Genre.NONFICTION || s.genre == Genre.HISTORY
        Species.MOTH -> s.night
        Species.TANUKI -> s.listened
        Species.SPROUT -> s.morning
        Species.GHOST -> s.genre == Genre.HORROR || s.genre == Genre.MYSTERY
        Species.WYRM -> s.timed && s.minutes >= Unlocks.WYRM_MINUTES
        Species.CHIMERA -> s.own
        Species.MAGPIE -> s.previousGenre != null && s.previousGenre == s.genre
        Species.HYDRA -> s.series
        Species.BAYUN -> s.reread
        Species.SNAIL -> s.timed && s.stillFraction >= 0.5f
        Species.SALAMANDER -> s.fire
        Species.AUTOMATON -> s.genre == Genre.SCIFI
        Species.PIXIE -> Unlocks.little(s.genre.name, s.bookPages, s.audio)
        Species.RAVEN -> s.quoted
        Species.SPHINX -> s.genre == Genre.CLASSIC
        Species.OWLET -> s.guest
        Species.WISP -> s.genre == Genre.FANTASY
        Species.LOVEBIRDS -> s.genre == Genre.ROMANCE
        Species.FERRET -> s.genre == Genre.MYSTERY
        Species.KRAKEN -> s.genre == Genre.ADVENTURE
        Species.HARE -> !s.audio && s.pages >= Unlocks.HARE_SPRINT
        Species.SLOTH -> s.weekend
        Species.TOAD -> s.drawn
        Species.MOUSE -> s.noted
        Species.RACCOON -> s.otherBook
        Species.MYNA -> s.foreign
        Species.YETI -> s.winter
        Species.TORTOISE -> s.aged
        Species.CHAMELEON -> s.cast
        Species.SPIDER -> s.bonded
        Species.BUMBLEBEE -> s.favLine
        Species.BOWERBIRD -> s.shelved
        Species.WEREWOLF -> s.otherForm
        Species.BAT -> s.dusk
        Species.JUMPER -> s.comics
        Species.MIMIC, Species.SLIME -> false
    }

    fun feast(sp: Species, s: Sitting): Feast {
        val parts = mutableListOf<Pair<Part, Int>>()
        // No page given after a ritual: the familiar eats the minutes by the candle instead.
        if (s.timed && s.pages == 0 && s.minutes > 0) {
            val minutes = s.minutes.coerceAtMost(MAX_MINUTES)
            parts += (if (s.listened) Part.LISTEN else Part.TIME) to minutes
            if (loves(sp, s)) parts += Part.FAVOURITE to (minutes * 0.5f).toInt().coerceAtLeast(1)
            if (s.finishedBook) parts += Part.BOOK_DONE to BOOK_DONE
            if (sp == Species.SLIME && s.item.isNotBlank()) parts += Part.ITEM to SLIME_ITEM
            return Feast(parts)
        }
        var pages = s.pages
        parts += Part.PAGES to s.pages
        if (s.timed) {
            // A fast reader is believed once the familiar knows their pace: someone always this quick isn't cheating.
            val base = if (s.ebook) MAX_PACE_EBOOK else MAX_PACE
            val rate = maxOf(base, (s.pace * OWN_PACE_SPARE).coerceAtMost(base * OWN_PACE_CAP))
            val allowed = (s.minutes * rate + 5).toInt()
            if (s.pages > allowed && !s.quick) {
                val cut = (s.pages - allowed) / 2
                parts += Part.SNIFF to -cut
                pages -= cut
            }
            if (pages > 0) parts += Part.RITUAL to (pages * 0.1f).toInt().coerceAtLeast(1)
            val still = (pages * 0.2f * s.stillFraction.coerceIn(0f, 1f)).toInt()
            if (still > 0) parts += Part.STILL to still
        }
        if (loves(sp, s) && pages > 0) parts += Part.FAVOURITE to (pages * if (sp == Species.PHOENIX) 1f else 0.5f).toInt().coerceAtLeast(1)
        if (s.finishedBook) {
            parts += Part.BOOK_DONE to BOOK_DONE
            if (sp == Species.MIMIC) parts += Part.FAVOURITE to MIMIC_FEAST
        }
        if (sp == Species.SLIME && s.item.isNotBlank()) parts += Part.ITEM to SLIME_ITEM
        return Feast(parts)
    }

}

/**
 * Guild errands: three from the board for the month, the same three for everyone in that month, and two smaller
 * ones each week from Monday (#42). [week] is the errand's size in a week; 0 for those that only fit a month.
 */
enum class Quest(val target: Int, val week: Int = 0) {
    STREAK(5, 3), PAGES(500, 120), TWO_BOOKS(2), LONG_BOOK(1), NEW_GENRE(1), NIGHTS(3, 1), HOUR(1, 1), STILL(5, 2);

    companion object {
        fun of(month: YearMonth): List<Quest> = entries.shuffled(Random(month.year * 12 + month.monthValue)).take(3)

        /** The week's two errands, from the Monday [monday] (an epoch day): others than the month's, while there are. */
        fun ofWeek(monday: Long): List<Quest> {
            val month = of(YearMonth.from(java.time.LocalDate.ofEpochDay(monday)))
            val pool = entries.filter { it.week > 0 }.shuffled(Random(monday * 31 + 7))
            return (pool.filter { it !in month } + pool.filter { it in month }).take(2)
        }
    }
}

class QuestState(val quest: Quest, val progress: Int, val month: YearMonth, val target: Int = quest.target, private val id: String = month.toString()) {
    val done: Boolean get() = progress >= target
    val key: String get() = "$id:${quest.name}"
    val weekly: Boolean get() = id.startsWith("W")
}

object Quests {
    /** The week's errands (#42): from Monday to Sunday, their smaller targets. */
    fun week(s: Stats): List<QuestState> {
        val monday = s.today.with(java.time.DayOfWeek.MONDAY)
        val from = monday.atStartOfDay(s.zone).toInstant().toEpochMilli()
        val to = monday.plusDays(7).atStartOfDay(s.zone).toInstant().toEpochMilli()
        val rs = s.readings.filter { it.end in from until to }
        return Quest.ofWeek(monday.toEpochDay()).map { q ->
            val p = when (q) {
                Quest.STREAK -> longestRun(rs.filter { it.counts }.flatMap { it.chainDays(s.zone) }.filter { !it.isBefore(monday) }.toSet())
                Quest.PAGES -> rs.sumOf { it.amount }
                Quest.NIGHTS -> rs.count { it.timed && it.counts && isNight(it.start, s.zone) }
                Quest.HOUR -> rs.count { it.timed && it.minutes >= 60 }
                Quest.STILL -> rs.count { it.stillSec >= 600 }
                else -> 0
            }
            QuestState(q, p.coerceAtMost(q.week), YearMonth.from(monday), q.week, "W" + monday)
        }
    }

    fun state(s: Stats, month: YearMonth = YearMonth.from(s.today)): List<QuestState> {
        fun inMonth(t: Long) = YearMonth.from(Instant.ofEpochMilli(t).atZone(s.zone)) == month
        val rs = s.readings.filter { inMonth(it.end) }
        val doneNow = s.finished.filter { it.finished != null && inMonth(it.finished) }
        val monthStart = month.atDay(1).atStartOfDay(s.zone).toInstant().toEpochMilli()
        val oldGenres = s.finished.filter { (it.finished ?: 0) < monthStart }.map { it.genre }.toSet()
        return Quest.of(month).map { q ->
            val p = when (q) {
                Quest.STREAK -> longestRun(rs.filter { it.counts }.flatMap { it.chainDays(s.zone) }.filter { YearMonth.from(it) == month }.toSet())
                Quest.PAGES -> rs.sumOf { it.amount }
                Quest.TWO_BOOKS -> doneNow.size
                Quest.LONG_BOOK -> doneNow.count { it.pages >= 300 }
                Quest.NEW_GENRE -> doneNow.count { it.genre !in oldGenres && it.genre != Genre.OTHER.name }
                Quest.NIGHTS -> rs.count { it.timed && it.counts && isNight(it.start, s.zone) }
                Quest.HOUR -> rs.count { it.timed && it.minutes >= 60 }
                Quest.STILL -> rs.count { it.stillSec >= 600 }
            }
            QuestState(q, p.coerceAtMost(q.target), month)
        }
    }
}

/** A year of reading, for the saga. */
class Year(private val s: Stats, val year: Int) {
    private fun inYear(t: Long) = Instant.ofEpochMilli(t).atZone(s.zone).year == year
    val books: List<Book> = s.finished.filter { it.finished != null && inYear(it.finished) }
    val pages: Int = s.readings.filter { inYear(it.end) }.sumOf { it.pages }
    val nights: Int = s.readings.count { inYear(it.end) && it.counts && isNight(it.start, s.zone) }
    val genre: Genre? = books.groupBy { Genre.of(it.genre) }.maxByOrNull { it.value.size }?.key
    val longest: Book? = books.maxByOrNull { it.pages }
    val bestStreak: Int = longestRun(s.readings.filter { inYear(it.end) && it.counts }.flatMap { it.chainDays(s.zone) }.filter { it.year == year }.toSet())
}

/** A cycle of books, gathered by the name typed on each volume. */
class Series(val name: String, val books: List<Book>) {
    val done: Int = books.count { it.shelfOf == Shelf.DONE }
    /** Every volume on the shelf is read, and there are at least two. */
    val complete: Boolean = books.size >= 2 && done == books.size
    val key: String get() = "series:" + name.lowercase()
    /** The volume to read next: the first one neither read nor put down; null once there's none. */
    val next: Book? = books.firstOrNull { it.shelfOf != Shelf.DONE && it.shelfOf != Shelf.ABANDONED }

    companion object {
        const val REWARD = 200

        fun all(books: List<Book>): List<Series> = books.filter { it.series.isNotBlank() }
            .groupBy { it.series.trim().lowercase() }
            .map { (_, list) -> Series(list.first().series.trim(), list.sortedWith(compareBy({ it.volume ?: Int.MAX_VALUE }, { it.added }))) }
            .sortedByDescending { s -> s.books.maxOf { it.finished ?: it.added } }
    }
}

/** Pages (and audiobook minutes) read on each day of [year]. */
fun daysOf(readings: List<Reading>, zone: ZoneId, year: Int): Map<LocalDate, Int> =
    readings.filter { Instant.ofEpochMilli(it.end).atZone(zone).year == year }
        .groupBy { Instant.ofEpochMilli(it.end).atZone(zone).toLocalDate() }
        .mapValues { (_, l) -> l.sumOf { it.amount } }
