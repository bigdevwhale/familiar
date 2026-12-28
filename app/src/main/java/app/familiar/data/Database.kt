package app.familiar.data

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** [ABANDONED]: put down for good, with [Book.finished] the day it was and [Book.note] why. */
enum class Shelf { READING, WANT, DONE, PAUSED, ABANDONED }

/** How a book is put on the plank: on end with its spine out, facing out, or lying in a pile. */
enum class Pose { STAND, FACE, LIE }

/** How a spine is drawn. [AUTO]: a strip of the cover if there's one, cloth otherwise. */
enum class SpineStyle { AUTO, CLOTH, LEATHER, PAPER, NIGHT, VELLUM, MODERN }

/** A book on the shelf. [page] is the last page read. */
@Entity(tableName = "books")
data class Book(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val author: String = "",
    /** Total pages (minutes for an audiobook); 0 when not known. */
    val pages: Int,
    /** [app.familiar.domain.Genre] name. */
    val genre: String,
    /** [Shelf] name. */
    val shelf: String = Shelf.READING.name,
    val page: Int = 0,
    val added: Long,
    val started: Long? = null,
    val finished: Long? = null,
    /** Stars in halves once finished: 1 is half a star, 10 is five (#60); null when not rated. */
    val rating: Int? = null,
    /** Cover picture address from a book catalogue, or empty for a drawn cover. */
    val cover: String = "",
    /** An audiobook: [pages] and [page] are minutes. */
    val audio: Boolean = false,
    /** The cycle this book belongs to, and its number in it; empty for a standalone book. */
    val series: String = "",
    val volume: Int? = null,
    /** The user's own shelves this book is on, one name per line. */
    @ColumnInfo(defaultValue = "") val tags: String = "",
    /** The reader's own genre or subgenre ([app.familiar.domain.OwnGenre] name); empty for none. */
    @ColumnInfo(defaultValue = "") val sub: String = "",
    /** A few words of the reader's own about the book: why it was put down, what it was like. */
    @ColumnInfo(defaultValue = "") val note: String = "",
    /** An e-book rather than one on paper; an audiobook is neither. */
    @ColumnInfo(defaultValue = "0") val ebook: Boolean = false,
    /** How it's put on the plank in the spines view ([Pose] name); empty for standing on end. */
    @ColumnInfo(defaultValue = "") val pose: String = "",
    /** How its spine looks: a [SpineStyle] name, or a picture of the reader's own ([Covers.LOCAL] address); empty for the usual. */
    @ColumnInfo(defaultValue = "") val spine: String = "",
    /** Where it stands when the shelf is in the reader's own order (1, 2, 3…); 0 for one never moved, which comes first. */
    @ColumnInfo(defaultValue = "0") val place: Int = 0,
    /** How many times it has been taken up again after being finished. */
    @ColumnInfo(defaultValue = "0") val reread: Int = 0,
    /** Its spine's height and thickness on the plank, in dp, set by hand (#58); 0 for the usual, from its title and pages. */
    @ColumnInfo(defaultValue = "0") val tall: Int = 0,
    @ColumnInfo(defaultValue = "0") val thick: Int = 0,
    /** Read in a flash by nature: a comic, manga, poems, a picture book (#83). The familiar never doubts its pace. */
    @ColumnInfo(defaultValue = "0") val quick: Boolean = false,
    /** Read in a language other than the reader's own: the myna's favourite. */
    @ColumnInfo(defaultValue = "0") val foreign: Boolean = false,
    /** Picked by the lottery: the toad's prophecy. */
    @ColumnInfo(defaultValue = "0") val drawn: Boolean = false,
    /** What the book is about, in the reader's own words or the catalogue's (#100); empty for none. */
    @ColumnInfo(defaultValue = "") val about: String = "",
) {
    val tagList: List<String> get() = tags.split('\n').map { it.trim() }.filter { it.isNotEmpty() }
    /** The last page you can reach: the book's end, or no limit when its length isn't known. */
    val cap: Int get() = if (pages > 0) pages else 99_999

    val shelfOf: Shelf get() = runCatching { Shelf.valueOf(shelf) }.getOrDefault(Shelf.READING)
    val poseOf: Pose get() = Pose.entries.firstOrNull { it.name == pose.substringBefore(':') } ?: Pose.STAND
    /** The pile it was put in by hand ("LIE:<pile>"); empty when it lies with whatever neighbours lie, or stands. */
    val pile: String get() = if (pose.startsWith("LIE:")) pose.removePrefix("LIE:") else ""
    /** The reader's own picture of the spine, or null. */
    val spinePicture: String? get() = spine.takeIf { it.startsWith(Covers.LOCAL) }
    val spineStyle: SpineStyle get() = SpineStyle.entries.firstOrNull { it.name == spine } ?: SpineStyle.AUTO
    val fraction: Float get() = if (pages <= 0) 0f else (page.toFloat() / pages).coerceIn(0f, 1f)

    companion object {
        /**
         * The page (or minute) [percent] of the way through a book of [pages]: the first one that [percentOf]
         * reads back as at least that much, so a typed 52% shows as 52%, not 51% (#29).
         */
        fun atPercent(pages: Int, percent: Int): Int = (pages * percent.coerceIn(0, 100) + 99) / 100

        /** How far [page] is through a book of [pages], in whole percent; 0 when its length isn't known. */
        fun percentOf(pages: Int, page: Int): Int = if (pages <= 0) 0 else (page.coerceIn(0, pages) * 100 / pages)
    }
}

/** One sitting with a book: a ritual with the candle, or pages logged by hand. */
@Entity(tableName = "readings")
data class Reading(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    /** The familiar that ate the mana. */
    val petId: Long,
    val start: Long,
    val end: Long,
    val fromPage: Int,
    val toPage: Int,
    val mana: Int,
    /** Read with the candle (a timed ritual) rather than logged afterwards. */
    val timed: Boolean,
    /** Seconds the phone lay face down. */
    val stillSec: Int = 0,
    /** Something from the book the slime swallowed. */
    val item: String = "",
    /** This sitting finished the book. */
    val finishedBook: Boolean = false,
    /** Listened rather than read, even if the book is on paper too. */
    @ColumnInfo(defaultValue = "0") val listened: Boolean = false,
    /** The sound it was read by ([Ambience] name); empty when there was none or it wasn't a ritual. */
    @ColumnInfo(defaultValue = "") val ambience: String = "",
) {
    val pages: Int get() = (toPage - fromPage).coerceAtLeast(0)
    /** What this sitting gave: its pages, or its minutes when no page was given (listening, reading by time). */
    val amount: Int get() = if (pages > 0) pages else if (timed) minutes else 0
    /** It counts as a day of reading. */
    val counts: Boolean get() = amount > 0
    val minutes: Int get() = ((end - start) / 60_000).toInt()

    /**
     * The days this sitting keeps the chain for: the day it ended and, when it ran past midnight,
     * the evening it began on too (reading from 23:30 to 00:10 keeps both days).
     */
    fun chainDays(zone: java.time.ZoneId): Set<java.time.LocalDate> {
        val last = java.time.Instant.ofEpochMilli(end).atZone(zone).toLocalDate()
        val first = java.time.Instant.ofEpochMilli(start).atZone(zone).toLocalDate()
        return if (first == last.minusDays(1)) setOf(first, last) else setOf(last)
    }
}

/** A familiar that has joined the den. [mana] is everything it has eaten. */
@Entity(tableName = "pets")
data class Pet(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** [app.familiar.domain.Species] name. */
    val species: String,
    val name: String,
    val joined: Long,
    val mana: Int = 0,
    val active: Boolean = false,
    /** Hatched in a rare colouring. */
    val shiny: Boolean = false,
    /** [app.familiar.domain.Trait] name; empty for familiars from before traits. */
    @ColumnInfo(defaultValue = "") val trait: String = "",
    /** [app.familiar.domain.Form] name, chosen once it is grown; empty before. */
    @ColumnInfo(defaultValue = "") val form: String = "",
)

/** Something a familiar brought back from a sitting (or a guest left), kept in the casket. */
@Entity(tableName = "finds")
data class Find(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** [app.familiar.domain.Trinket] name. */
    val kind: String,
    val at: Long,
    val petId: Long,
    /** The sitting it came from; 0 for a guest's gift. */
    val readingId: Long = 0,
)

/** A line copied out of a book, kept in the album of quotes. */
@Entity(tableName = "quotes")
data class Quote(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val text: String,
    /** The page it is on (the minute, for an audiobook); 0 when not said. */
    val page: Int = 0,
    val at: Long,
    /** The reader's own note made while reading, not a line of the book (#67). */
    @ColumnInfo(defaultValue = "0") val note: Boolean = false,
    /** A picture the reader put with it, a hero or a map ([Covers.LOCAL] address, #100); empty for none. */
    @ColumnInfo(defaultValue = "") val picture: String = "",
    /** A favourite line, starred to find it again (#144). */
    @ColumnInfo(defaultValue = "0") val fav: Boolean = false,
)

/** Someone in a book (#146): who they are, in the reader's words, and a picture of them if the reader has one. */
@Entity(tableName = "characters")
data class Person(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val name: String,
    val about: String = "",
    /** [Covers.LOCAL] address, like a note's picture; empty for none. */
    val picture: String = "",
    val at: Long,
    /** Their part in the story ([app.familiar.ui.books.Role] name): the hero, an ally, the villain; empty when not said. */
    val role: String = "",
    /** They belong to the whole cycle [bookId] is a volume of, and show in every volume (#159). */
    @ColumnInfo(defaultValue = "0") val shared: Boolean = false,
    /** Where the reader put them on the map of who is who (#161), in dp from its middle; null while they stand where the map puts them. */
    val x: Float? = null,
    val y: Float? = null,
)

/** How two people of a book stand to each other (#146): «brother», «enemy», «loves»; read from [fromId] to [toId]. */
@Entity(tableName = "bonds")
data class Bond(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val fromId: Long,
    val toId: Long,
    val label: String = "",
    /** What kind of bond ([app.familiar.ui.books.Tie] name): friends, love, family, enemies; [label] is the reader's own word for it. */
    val kind: String = "",
    /** It goes both ways: friends to each other, not one to the other (#165). */
    @ColumnInfo(defaultValue = "0") val mutual: Boolean = false,
    /** The glyph ([app.familiar.ui.books.TieGlyph] name) and colour the reader gave a bond in their own words (#167); empty and 0 for the kind's. */
    @ColumnInfo(defaultValue = "") val icon: String = "",
    @ColumnInfo(defaultValue = "0") val argb: Long = 0,
)

class Snapshot(
    val books: List<Book>, val readings: List<Reading>, val pets: List<Pet>, val finds: List<Find> = emptyList(), val quotes: List<Quote> = emptyList(),
    val characters: List<Person> = emptyList(), val bonds: List<Bond> = emptyList(),
)

@Dao
abstract class FamiliarDao {
    @Query("SELECT * FROM books ORDER BY added DESC")
    abstract fun observeBooks(): Flow<List<Book>>

    @Query("SELECT * FROM books ORDER BY added DESC")
    abstract suspend fun books(): List<Book>

    @Query("SELECT * FROM books WHERE id = :id")
    abstract suspend fun book(id: Long): Book?

    @Insert abstract suspend fun insertBook(b: Book): Long
    @Update abstract suspend fun updateBook(b: Book)
    @Delete abstract suspend fun deleteBook(b: Book)

    @Query("SELECT * FROM readings ORDER BY start")
    abstract fun observeReadings(): Flow<List<Reading>>

    @Query("SELECT * FROM readings ORDER BY start")
    abstract suspend fun readings(): List<Reading>

    @Insert abstract suspend fun insertReading(r: Reading): Long
    @Update abstract suspend fun updateReading(r: Reading)
    @Delete abstract suspend fun deleteReading(r: Reading)

    @Query("DELETE FROM readings WHERE bookId = :bookId")
    abstract suspend fun deleteReadingsOf(bookId: Long)

    @Query("SELECT * FROM pets ORDER BY joined")
    abstract fun observePets(): Flow<List<Pet>>

    @Query("SELECT * FROM pets ORDER BY joined")
    abstract suspend fun pets(): List<Pet>

    @Query("SELECT * FROM pets WHERE active = 1 LIMIT 1")
    abstract suspend fun activePet(): Pet?

    @Insert abstract suspend fun insertPet(p: Pet): Long
    @Update abstract suspend fun updatePet(p: Pet)

    @Query("UPDATE pets SET mana = mana + :mana WHERE id = :id")
    abstract suspend fun feed(id: Long, mana: Int)

    @Query("UPDATE pets SET active = (id = :id)")
    abstract suspend fun activate(id: Long)

    @Query("SELECT * FROM finds ORDER BY at")
    abstract fun observeFinds(): Flow<List<Find>>

    @Query("SELECT * FROM finds ORDER BY at")
    abstract suspend fun finds(): List<Find>

    @Insert abstract suspend fun insertFind(f: Find): Long

    @Query("SELECT * FROM quotes ORDER BY at DESC")
    abstract fun observeQuotes(): Flow<List<Quote>>

    @Query("SELECT * FROM quotes ORDER BY at DESC")
    abstract suspend fun quotes(): List<Quote>

    @Insert abstract suspend fun insertQuote(q: Quote): Long
    @Update abstract suspend fun updateQuote(q: Quote)
    @Delete abstract suspend fun deleteQuote(q: Quote)

    @Query("DELETE FROM quotes WHERE bookId = :bookId")
    abstract suspend fun deleteQuotesOf(bookId: Long)

    @Query("SELECT * FROM characters ORDER BY at")
    abstract fun observeCharacters(): Flow<List<Person>>

    @Query("SELECT * FROM characters ORDER BY at")
    abstract suspend fun characters(): List<Person>

    @Insert abstract suspend fun insertCharacter(c: Person): Long
    @Update abstract suspend fun updateCharacter(c: Person)
    @Delete protected abstract suspend fun deleteCharacterRow(c: Person)

    @Query("DELETE FROM bonds WHERE fromId = :id OR toId = :id")
    protected abstract suspend fun deleteBondsWith(id: Long)

    /** Someone leaves the book, and every bond they had with it. */
    @Transaction
    open suspend fun deleteCharacter(c: Person) {
        deleteBondsWith(c.id)
        deleteCharacterRow(c)
    }

    @Query("SELECT * FROM bonds")
    abstract fun observeBonds(): Flow<List<Bond>>

    @Query("SELECT * FROM bonds")
    abstract suspend fun bonds(): List<Bond>

    @Insert abstract suspend fun insertBond(b: Bond): Long
    @Update abstract suspend fun updateBond(b: Bond)
    @Delete abstract suspend fun deleteBond(b: Bond)

    /** Several bonds changed at once: one's own kind of bond renamed, given another glyph or taken away everywhere (#166). */
    @Transaction
    open suspend fun updateBonds(l: List<Bond>) = l.forEach { updateBond(it) }

    /**
     * Writes [b] down, new when its id is 0. A bond that goes both ways takes the place of the same one drawn the other
     * way before; and every bond in the same words, in any book, takes its glyph and colour.
     */
    @Transaction
    open suspend fun saveBond(b: Bond) {
        val id = if (b.id == 0L) insertBond(b) else { updateBond(b); b.id }
        bonds().forEach { o ->
            when {
                o.id == id -> {}
                b.mutual && o.fromId == b.toId && o.toId == b.fromId && app.familiar.domain.Cast.sameTie(o, b) -> deleteBond(o)
                b.label.isNotBlank() && app.familiar.domain.Cast.sameTie(o, b) && (o.icon != b.icon || o.argb != b.argb) -> updateBond(o.copy(icon = b.icon, argb = b.argb))
            }
        }
    }

    /** Several people changed at once: a part renamed or taken away everywhere (#164). */
    @Transaction
    open suspend fun updateCharacters(l: List<Person>) = l.forEach { updateCharacter(it) }

    /** Copies of [people] and of the [bonds] between them, for the book [to] (#163). */
    @Transaction
    open suspend fun copyCast(people: List<Person>, bonds: List<Bond>, to: Long, at: Long) {
        val ids = people.withIndex().associate { (i, p) -> p.id to insertCharacter(p.copy(id = 0, bookId = to, at = at + i, shared = false)) }
        bonds.forEach { b ->
            val from = ids[b.fromId] ?: return@forEach
            val other = ids[b.toId] ?: return@forEach
            insertBond(b.copy(id = 0, bookId = to, fromId = from, toId = other))
        }
    }

    /** Books put in another order in one go: written one by one, each half-made order was shown for a moment (#160). */
    @Transaction
    open suspend fun updateBooks(l: List<Book>) = l.forEach { updateBook(it) }

    /**
     * Removes a book with its sittings, the lines copied out of it and its people. Those of the whole cycle, and the
     * bonds between them, stay with another volume while there is one.
     */
    @Transaction
    open suspend fun removeBook(b: Book) {
        deleteReadingsOf(b.id)
        deleteQuotesOf(b.id)
        val heir = books().firstOrNull { it.id != b.id && app.familiar.domain.Cast.sameCycle(it, b) }
        val people = characters()
        val staying = if (heir == null) emptySet() else people.filter { it.shared && it.bookId == b.id }.map { it.id }.toSet()
        people.filter { it.bookId == b.id }.forEach { p -> if (p.id in staying) updateCharacter(p.copy(bookId = heir!!.id)) else deleteCharacter(p) }
        val cycle = characters().filter { it.shared }.map { it.id }.toSet()
        bonds().filter { it.bookId == b.id }.forEach { k ->
            if (heir != null && k.fromId in cycle && k.toId in cycle) updateBond(k.copy(bookId = heir.id)) else deleteBond(k)
        }
        deleteBook(b)
    }

    @Transaction
    open suspend fun snapshot() = Snapshot(books(), readings(), pets(), finds(), quotes(), characters(), bonds())

    @Query("DELETE FROM books") protected abstract suspend fun clearBooks()
    @Query("DELETE FROM readings") protected abstract suspend fun clearReadings()
    @Query("DELETE FROM pets") protected abstract suspend fun clearPets()
    @Query("DELETE FROM finds") protected abstract suspend fun clearFinds()
    @Query("DELETE FROM quotes") protected abstract suspend fun clearQuotes()
    @Query("DELETE FROM characters") protected abstract suspend fun clearCharacters()
    @Query("DELETE FROM bonds") protected abstract suspend fun clearBonds()
    @Insert protected abstract suspend fun insertCharacters(l: List<Person>)
    @Insert protected abstract suspend fun insertBonds(l: List<Bond>)
    @Insert protected abstract suspend fun insertQuotes(l: List<Quote>)
    @Insert protected abstract suspend fun insertFinds(l: List<Find>)
    @Insert protected abstract suspend fun insertBooks(l: List<Book>)
    @Insert protected abstract suspend fun insertReadings(l: List<Reading>)
    @Insert protected abstract suspend fun insertPets(l: List<Pet>)

    /** Books brought from another site, all or none. */
    @Transaction
    open suspend fun addBooks(l: List<Book>) = insertBooks(l)

    @Transaction
    open suspend fun replaceAll(s: Snapshot) {
        clearBooks(); clearReadings(); clearPets(); clearFinds(); clearQuotes(); clearCharacters(); clearBonds()
        insertBooks(s.books); insertReadings(s.readings); insertPets(s.pets); insertFinds(s.finds); insertQuotes(s.quotes); insertCharacters(s.characters); insertBonds(s.bonds)
    }
}

// Every schema change gets a new version and a migration that keeps what's there (1.1.0 lost data without one).
@Database(
    entities = [Book::class, Reading::class, Pet::class, Find::class, Quote::class, Person::class, Bond::class],
    version = 17,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 2, to = 3), AutoMigration(from = 3, to = 4), AutoMigration(from = 4, to = 5), AutoMigration(from = 5, to = 6), AutoMigration(from = 6, to = 7), AutoMigration(from = 7, to = 8), AutoMigration(from = 8, to = 9), AutoMigration(from = 9, to = 10), AutoMigration(from = 14, to = 15)],
)
abstract class FamiliarDatabase : RoomDatabase() {
    abstract fun dao(): FamiliarDao

    companion object {
        fun create(context: Context, name: String = "familiar.db"): FamiliarDatabase =
            Room.databaseBuilder(context.applicationContext, FamiliarDatabase::class.java, name)
                // Only a database older than the migrations (1.0.0) starts fresh (and onboarding again, see FamiliarApp).
                .addMigrations(M10_11, M11_12, M12_13, M13_14, M14_15, M15_16, M16_17)
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
    }
}

/** Quotes can be the reader's own notes (#67); stars come in halves, so the old whole stars double (#60). */
internal val M10_11 = object : androidx.room.migration.Migration(10, 11) {
    override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `quotes` ADD COLUMN `note` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("UPDATE `books` SET `rating` = `rating` * 2 WHERE `rating` IS NOT NULL")
    }
}

/** A book can be one that is read in a flash (#83). */
internal val M11_12 = object : androidx.room.migration.Migration(11, 12) {
    override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `books` ADD COLUMN `quick` INTEGER NOT NULL DEFAULT 0")
    }
}

/** A book can be in another language (the myna) and picked by the lottery (the toad). */
internal val M12_13 = object : androidx.room.migration.Migration(12, 13) {
    override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `books` ADD COLUMN `foreign` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `books` ADD COLUMN `drawn` INTEGER NOT NULL DEFAULT 0")
    }
}

/** A book can say what it is about, and a note can carry a picture (#100). */
internal val M13_14 = object : androidx.room.migration.Migration(13, 14) {
    override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `books` ADD COLUMN `about` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `quotes` ADD COLUMN `picture` TEXT NOT NULL DEFAULT ''")
    }
}

/** A book's characters and the bonds between them, and a favourite quote. Without it an update would wipe the library. */
internal val M14_15 = object : androidx.room.migration.Migration(14, 15) {
    override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `quotes` ADD COLUMN `fav` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("CREATE TABLE IF NOT EXISTS `characters` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `bookId` INTEGER NOT NULL, `name` TEXT NOT NULL, `about` TEXT NOT NULL, `picture` TEXT NOT NULL, `at` INTEGER NOT NULL, `role` TEXT NOT NULL)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `bonds` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `bookId` INTEGER NOT NULL, `fromId` INTEGER NOT NULL, `toId` INTEGER NOT NULL, `label` TEXT NOT NULL, `kind` TEXT NOT NULL)")
    }
}

/** A character can belong to the whole cycle (#159). */
internal val M15_16 = object : androidx.room.migration.Migration(15, 16) {
    override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `characters` ADD COLUMN `shared` INTEGER NOT NULL DEFAULT 0")
    }
}

/** A bond can go both ways and have a glyph and colour of its own (#165, #167); a character keeps the place they were put at on the map (#161). */
internal val M16_17 = object : androidx.room.migration.Migration(16, 17) {
    override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `characters` ADD COLUMN `x` REAL")
        db.execSQL("ALTER TABLE `characters` ADD COLUMN `y` REAL")
        db.execSQL("ALTER TABLE `bonds` ADD COLUMN `mutual` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `bonds` ADD COLUMN `icon` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `bonds` ADD COLUMN `argb` INTEGER NOT NULL DEFAULT 0")
    }
}
