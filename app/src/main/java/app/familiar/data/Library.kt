package app.familiar.data

import app.familiar.domain.Feast
import app.familiar.domain.Finds
import app.familiar.domain.Form
import app.familiar.domain.Genre
import app.familiar.domain.Mana
import app.familiar.domain.Season
import app.familiar.domain.Species
import app.familiar.domain.Stage
import app.familiar.domain.Trait
import app.familiar.domain.Trinket
import app.familiar.domain.Unlocks
import app.familiar.domain.isDusk
import app.familiar.domain.isMorning
import app.familiar.domain.isNight
import java.time.Instant
import java.time.ZoneId

/** The writes that feed the familiar: a sitting with a book, a guild reward. */
object Library {
    /** [crumbs]: what fell from the table to the familiar keeping company, [companionId]. */
    class Result(val reading: Reading, val feast: Feast, val petId: Long, val manaBefore: Int, val find: Trinket? = null, val crumbs: Int = 0, val companionId: Long = 0)

    /** The share of a feast that falls to the companion: a tenth. */
    const val CRUMBS = 10

    /** Records reading [book] up to [toPage] and feeds the active familiar. */
    suspend fun sit(
        dao: FamiliarDao,
        book: Book,
        fromPage: Int,
        toPage: Int,
        start: Long,
        end: Long,
        timed: Boolean,
        stillSec: Int = 0,
        listened: Boolean = false,
        item: String = "",
        finish: Boolean = false,
        zone: ZoneId = ZoneId.systemDefault(),
        /** Quiet days kept by guardian candles, part of the streak. */
        guarded: Set<java.time.LocalDate> = emptySet(),
        /** The sound it was read by ([Ambience] name), or empty. */
        ambience: String = "",
        /** A friend's familiar is staying in the den. */
        guest: Boolean = false,
        /** The familiar keeping the active one company (its id), or 0: it gets the crumbs. */
        companionId: Long = 0,
        /** The reader asked the familiars to take the pages on trust: nothing is too quick (#104). */
        trust: Boolean = false,
    ): Result? {
        val pet = dao.activePet() ?: dao.pets().firstOrNull() ?: return null
        val sp = Species.of(pet.species)
        val to = toPage.coerceIn(0, book.cap)
        val done = finish || (book.pages > 0 && to >= book.pages)
        val past = dao.readings()
        val books = dao.books().associateBy { it.id }
        val previousBook = past.maxByOrNull { it.end }?.bookId
        val previousGenre = past.filter { it.bookId != book.id }.maxByOrNull { it.end }?.let { books[it.bookId] }?.let { Genre.of(it.genre) }
        val lastEnd = past.filter { it.counts }.maxOfOrNull { it.end }
        val gapDays = lastEnd?.let { ((start - it) / 86_400_000L).toInt() } ?: 0
        val days = past.filter { it.counts }.flatMap { it.chainDays(zone) }.toSet() +
            Reading(bookId = 0, petId = 0, start = start, end = end, fromPage = 0, toPage = 0, mana = 0, timed = timed).chainDays(zone) + guarded
        var d = Instant.ofEpochMilli(end).atZone(zone).toLocalDate()
        var streak = 0
        while (d in days) { streak++; d = d.minusDays(1) }
        val minutes = ((end - start) / 60_000).toInt()
        // The last timed sittings with books of the same kind (e-book or paper, and not one read in a flash):
        // how fast this reader really reads.
        val pace = Mana.ownPace(
            past.filter { it.timed && !it.listened && books[it.bookId]?.let { b -> !b.audio && !b.quick && b.ebook == book.ebook } == true }
                .sortedByDescending { it.end }.take(20).map { it.pages to it.minutes }
        )
        val cast = app.familiar.domain.Cast.of(book, books.values.toList(), dao.characters(), dao.bonds())
        val feast = Mana.feast(
            sp,
            Mana.Sitting(
                pages = (to - fromPage).coerceAtLeast(0), timed = timed, minutes = minutes,
                stillFraction = if (end > start) stillSec * 1000f / (end - start) else 0f,
                night = isNight(start, zone), genre = Genre.of(book.genre), previousGenre = previousGenre,
                bookPages = book.pages, streak = streak, gapDays = gapDays, finishedBook = done && book.shelfOf != Shelf.DONE,
                item = item, listened = listened, morning = isMorning(start, zone), own = book.sub.isNotBlank(),
                ebook = book.ebook, series = book.series.isNotBlank(), reread = book.reread > 0, fire = ambience == Ambience.FIRE.name,
                quoted = dao.quotes().any { it.bookId == book.id && !it.note }, guest = guest, audio = book.audio,
                pace = pace, quick = book.quick || trust,
                weekend = Instant.ofEpochMilli(start).atZone(zone).dayOfWeek.let { it == java.time.DayOfWeek.SATURDAY || it == java.time.DayOfWeek.SUNDAY },
                drawn = book.drawn, noted = dao.quotes().any { it.bookId == book.id && it.note },
                otherBook = previousBook != null && previousBook != book.id, foreign = book.foreign,
                winter = Instant.ofEpochMilli(start).atZone(zone).monthValue.let { it == 12 || it <= 2 },
                aged = start - book.added >= Unlocks.TORTOISE_WAIT_DAYS * 86_400_000L,
                cast = cast.people.isNotEmpty(),
                bonded = cast.bonds.isNotEmpty(),
                favLine = dao.quotes().any { it.bookId == book.id && it.fav && !it.note },
                shelved = book.tagList.isNotEmpty(),
                dusk = isDusk(start, zone),
                comics = Genre.comics(book.genre, book.sub),
                otherForm = (Form.of(pet.form).takeIf { it != Form.NONE } ?: Form.choose(meals(pet.id, past, books)))
                    .let { mine -> mine != Form.NONE && Form.of(Genre.of(book.genre)) != mine },
            ),
        )
        val reading = Reading(
            bookId = book.id, petId = pet.id, start = start, end = end, fromPage = fromPage, toPage = to, mana = feast.total,
            timed = timed, stillSec = stillSec, item = item.trim(), finishedBook = done && book.shelfOf != Shelf.DONE, listened = listened,
            ambience = ambience,
        )
        val id = dao.insertReading(reading)
        dao.updateBook(
            book.copy(
                page = if (done && book.pages > 0) book.pages else maxOf(book.page, to),
                shelf = if (done) Shelf.DONE.name else Shelf.READING.name,
                started = book.started ?: start,
                finished = if (done) (book.finished ?: end) else book.finished,
            )
        )
        dao.feed(pet.id, feast.total)
        val companion = dao.pets().firstOrNull { it.id == companionId && it.id != pet.id }
        val crumbs = if (companion != null) feast.total / CRUMBS else 0
        if (companion != null && crumbs > 0) {
            dao.feed(companion.id, crumbs)
            if (companion.mana < Stage.ADULT.from && companion.mana + crumbs >= Stage.ADULT.from) settleForms(dao)
        }
        // Grown up now, or already grown and perhaps about to change its form.
        if (pet.mana + feast.total >= Stage.ADULT.from) settleForms(dao)
        // Now and then the familiar brings something back from the story.
        val day = Instant.ofEpochMilli(end).atZone(zone).toLocalDate()
        val find = Finds.roll(
            seed = id * 7_919 + pet.id * 104_729 + start, amount = reading.amount, genre = Genre.of(book.genre),
            trait = Trait.of(pet.trait, pet.joined), season = Season.of(day), owned = dao.finds().mapNotNull { Trinket.of(it.kind) }.toSet(),
        )
        if (find != null) dao.insertFind(Find(kind = find.name, at = end, petId = pet.id, readingId = id))
        return Result(reading.copy(id = id), feast, pet.id, pet.mana, find, crumbs, companion?.id ?: 0)
    }

    /**
     * Takes back a sitting logged by mistake (#136): its mana leaves the familiar that ate it, and if it was what moved the
     * bookmark last, the bookmark goes back to where the sittings left now end.
     */
    suspend fun removeSitting(dao: FamiliarDao, r: Reading) {
        dao.deleteReading(r)
        dao.pets().firstOrNull { it.id == r.petId }?.let { dao.updatePet(it.copy(mana = (it.mana - r.mana).coerceAtLeast(0))) }
        val book = dao.book(r.bookId) ?: return
        if (book.shelfOf != Shelf.DONE && book.page == r.toPage)
            dao.updateBook(book.copy(page = dao.readings().filter { it.bookId == book.id && it.toPage > it.fromPage }.maxOfOrNull { it.toPage } ?: r.fromPage.coerceAtMost(book.page)))
    }

    /**
     * Gives every grown familiar without a form the one its meals lean to, and lets one fed long on other books be
     * reborn in their form (#132).
     */
    suspend fun settleForms(dao: FamiliarDao) {
        val pets = dao.pets().filter { Stage.of(it.mana) >= Stage.ADULT }
        if (pets.isEmpty()) return
        val books = dao.books().associateBy { it.id }
        val readings = dao.readings()
        for (p in pets) {
            val meals = meals(p.id, readings, books)
            if (p.form.isBlank()) dao.updatePet(p.copy(form = Form.choose(meals).name))
            else Form.drift(Form.of(p.form), meals)?.let { dao.updatePet(p.copy(form = it.name)) }
        }
    }

    /** What a familiar ate, as the genre of each sitting's book and its mana. */
    fun meals(petId: Long, readings: List<Reading>, books: Map<Long, Book>): List<Pair<Genre, Int>> =
        readings.filter { it.petId == petId && it.mana > 0 }.sortedBy { it.end }.map { Genre.of(books[it.bookId]?.genre ?: "") to it.mana }

    /** A guest leaves a little gift, once a day; returns it, or null if it already left one today. */
    suspend fun guestGift(dao: FamiliarDao, seed: Long, now: Long = System.currentTimeMillis()): Trinket? {
        val pet = dao.activePet() ?: return null
        val owned = dao.finds().mapNotNull { Trinket.of(it.kind) }.toSet()
        val pool = Trinket.entries.filter { it.common }
        val fresh = pool.filter { it !in owned }.ifEmpty { pool }
        val t = fresh[Math.floorMod(seed, fresh.size.toLong()).toInt()]
        dao.insertFind(Find(kind = t.name, at = now, petId = pet.id))
        return t
    }

    /** Takes a finished book up again from its first page. Its sittings stay; it is dated anew when finished again. */
    suspend fun reread(dao: FamiliarDao, book: Book, now: Long = System.currentTimeMillis()) {
        dao.updateBook(book.copy(shelf = Shelf.READING.name, page = 0, reread = book.reread + 1, started = now, finished = null))
    }

    /**
     * Takes back a finish marked by mistake: the book goes back to the shelf it is read from, at [page], and the
     * sitting that finished it no longer did, so its familiar gives back the finishing bonus (else finishing it
     * again would feed it twice). A sitting that went past [page] is cut to it.
     */
    suspend fun unfinish(dao: FamiliarDao, book: Book, page: Int) {
        val at = if (book.pages > 0) page.coerceIn(0, book.pages - 1) else page.coerceAtLeast(0)
        val last = dao.readings().filter { it.bookId == book.id && it.finishedBook }.maxByOrNull { it.end }
        if (last != null) {
            val pet = dao.pets().firstOrNull { it.id == last.petId }
            val bonus = Mana.BOOK_DONE + if (pet?.species == Species.MIMIC.name) Mana.MIMIC_FEAST else 0
            val back = minOf(bonus, last.mana, pet?.mana ?: 0)
            dao.updateReading(last.copy(finishedBook = false, mana = last.mana - back, toPage = at.coerceIn(last.fromPage, last.toPage)))
            if (pet != null && back > 0) dao.feed(pet.id, -back)
        }
        dao.updateBook(book.copy(shelf = Shelf.READING.name, page = at, finished = null))
    }

    suspend fun reward(dao: FamiliarDao, mana: Int) {
        dao.activePet()?.let { dao.feed(it.id, mana) }
        settleForms(dao)
    }

    /** Brings a familiar into the den (as an egg) and makes it the one you read with. */
    suspend fun adopt(dao: FamiliarDao, sp: Species, name: String, now: Long = System.currentTimeMillis()): Long {
        val existing = dao.pets().firstOrNull { it.species == sp.name }
        // One egg in sixteen hatches in a rare colouring.
        val id = existing?.id ?: dao.insertPet(
            Pet(species = sp.name, name = name, joined = now, trait = Trait.entries.random().name)
        )
        dao.activate(id)
        return id
    }
}
