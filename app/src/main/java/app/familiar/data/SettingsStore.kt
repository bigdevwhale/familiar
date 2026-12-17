package app.familiar.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore("settings")

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Background sound during a ritual, synthesised on the phone. */
enum class Ambience { OFF, FIRE, RAIN }

/** A ritual in progress; kept in settings so it survives the app being closed. */
/** [rang]: the bell has told that the candle burned out, so it doesn't again. */
/** [sleepAt]: when the sleep timer stops the listening (and whatever is playing); 0 when it isn't set. */
data class Ritual(
    val bookId: Long, val start: Long, val fromPage: Int, val page: Int, val stillMs: Long, val listen: Boolean = false, val rang: Boolean = false, val sleepAt: Long = 0,
    /** Paused since then (0 when burning), and the time already spent paused (#70). */
    val pausedAt: Long = 0, val pausedMs: Long = 0,
    /** Frozen at the tap that opened the summary, even across a process restart. */
    val stoppedAt: Long = 0,
) {
    /** The moment the sitting ends if it were closed at [now]: no later than the sleep timer. */
    fun endAt(now: Long): Long {
        val end = if (stoppedAt > 0) minOf(stoppedAt, now) else now
        return if (sleepAt in (start + 1)..end) sleepAt else end
    }
    val paused: Boolean get() = pausedAt > 0 || stoppedAt > 0
    fun stop(now: Long) = if (stoppedAt > 0) this else copy(stoppedAt = endAt(now))
    fun continueReading(now: Long): Ritual {
        if (stoppedAt == 0L) return this
        // Preserve a manual pause. A sleep timer that already fired remains final.
        val delay = (now - stoppedAt).coerceAtLeast(0)
        return copy(
            stoppedAt = 0,
            pausedMs = if (pausedAt > 0 || sleepAt == stoppedAt) pausedMs else pausedMs + delay,
            sleepAt = if (sleepAt > stoppedAt) sleepAt + delay else sleepAt,
        )
    }
    /** All the time the candle stood paused up to [now]. */
    fun pausedTotal(now: Long): Long = pausedMs + if (pausedAt in 1..now) now - pausedAt else 0
    /** The time really spent reading up to [now]: pauses don't count. */
    fun elapsed(now: Long): Long = endAt(now).let { e -> (e - start - pausedTotal(e)).coerceAtLeast(0) }
    fun pause(now: Long) = if (paused) this else copy(pausedAt = now)
    fun resume(now: Long) = if (!paused || stoppedAt > 0) this else copy(pausedAt = 0, pausedMs = pausedMs + (now - pausedAt).coerceAtLeast(0))
}

data class Settings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val onboarded: Boolean = false,
    val name: String = "",
    /** Pages a day that make the familiar full. */
    val dailyGoal: Int = 20,
    /** How long the ritual candle burns, minutes. */
    val candleMin: Int = 30,
    val ambience: Ambience = Ambience.FIRE,
    /** A chime and a buzz when the candle burns out, so reading doesn't run on unnoticed. */
    val candleBell: Boolean = true,
    /** The familiar takes the pages on trust (#104): no sniffing at a sitting that looks too quick for its minutes. */
    val trust: Boolean = false,
    /** The bell rings as an alarm does: heard with the phone face down, on silent or in do-not-disturb (#24). */
    val candleLoud: Boolean = false,
    /** A rustle when a page is turned. */
    val pageSound: Boolean = true,
    val haptics: Boolean = true,
    /** Dim the screen while the phone lies face down. */
    val stillDim: Boolean = true,
    /** The familiars as they were before 1.10: drawn in code, with seasonal hats and form crowns. */
    val classicArt: Boolean = false,
    /** Daily reminder, minutes after midnight; -1 when off. */
    val remindAt: Int = -1,
    val ritual: Ritual? = null,
    /** Species already celebrated as found. */
    val seenUnlocks: Set<String> = emptySet(),
    /** "petId:stage" already celebrated. */
    val seenStages: Set<String> = emptySet(),
    /** Eggs already looked at in the bestiary, so the den's dot only lights for new ones. */
    val seenEggs: Set<String> = emptySet(),
    /** "yyyy-mm:questId" whose reward was taken. */
    val claimed: Set<String> = emptySet(),
    /** Sparks spent on the den; sparks earned equal all mana ever eaten. */
    val spent: Int = 0,
    /** Den furniture bought, and the pieces standing in the room. */
    val owned: Set<String> = emptySet(),
    val placed: Set<String> = emptySet(),
    /** Where the den's pieces were moved to by hand (#96), "<piece>|<dx>,<dy>" each, see [app.familiar.ui.pix.Moves]. */
    val denMoves: Set<String> = emptySet(),
    /** Books to finish this year; 0 when there's no goal. */
    val yearGoal: Int = 0,
    /** In a ritual, count pages at the end instead of turning them on screen. */
    val pagesAtEnd: Boolean = false,
    /** The user's own shelves, in the order they were made. */
    val shelves: List<String> = emptyList(),
    /** Guardian candles waiting to keep the streak. */
    val candles: Int = 0,
    /** Quiet days a candle burned for, yyyy-mm-dd. */
    val guarded: Set<String> = emptySet(),
    /** Days burned for that the den hasn't told about yet. */
    val burnedNews: Set<String> = emptySet(),
    /** The morning a dream was last told, yyyy-mm-dd. */
    val dreamDay: String = "",
    /** Genres dreamt of at least once, for the album. */
    val dreams: Set<String> = emptySet(),
    /** A guest's visiting card and when it leaves. */
    val guest: String = "",
    val guestUntil: Long = 0,
    /** "guest key|yyyy-mm-dd" of gifts already left, one a day per guest. */
    val gifts: Set<String> = emptySet(),
    /** The reader's own genres and subgenres, in the order they were made. */
    val genres: List<app.familiar.domain.OwnGenre> = emptyList(),
    /** How the shelf is sorted ([app.familiar.ui.books.Sort] name), and shown as a list rather than covers. */
    val shelfSort: String = "",
    /** The shelf the Shelf tab opens on (#94): a [Shelf] name, "all", or "own:<name>"; empty for Reading. */
    val shelfStart: String = "",
    val shelfList: Boolean = false,
    /** The shelf shown as spines on planks; wins over [shelfList]. */
    val shelfSpines: Boolean = false,
    /** How each shelf tab is shown, by its key (COVERS, LIST or SPINES), once picked there (#84); others follow the two above. */
    val shelfViews: Map<String, String> = emptyMap(),
    /** The planks of the spines view: their wood and trim ([app.familiar.ui.books.Wood], [app.familiar.ui.books.Trim] names),
     *  and what stands at the end of each ("<plank>:<ornament>" a line, see [app.familiar.ui.books.Decor]). */
    val shelfWood: String = "",
    val shelfTrim: String = "",
    val shelfDecor: String = "",
    val shelfScenes: Set<String> = emptySet(),
    val shelfImages: Set<String> = emptySet(),
    val shelfTexture: String = "",
    val shelfWall: String = "",
    /** Shelf defaults and individual overrides, keyed by the first book or bookend on a row. */
    val shelfOptions: Map<String, String> = emptyMap(),
    /** How big the books on the planks are, in percent of their usual size (#58); a book sized by hand keeps its own. */
    val shelfScale: Int = 100,
    /** Zoom the whole plank, including hand-sized books, gaps and decorations. */
    val shelfZoom: Int = 100,
    /** Every book on the planks of one height, rather than each its own; one sized by hand keeps its own. */
    val shelfEven: Boolean = false,
    /** Books that start a new plank of their own, by id (#65): the plank before stays as full as it is. */
    val shelfBreaks: Set<String> = emptySet(),
    /** The tree bears only this year's books rather than every book ever finished. */
    val treeYear: Boolean = false,
    /** The picture behind every screen ([app.familiar.ui.Backdrops] key), and when the reader's own was last picked. */
    val backdrop: String = "",
    val backdropStamp: Long = 0,
    /** The familiar that keeps the active one company in the den (its id), or 0. */
    val companion: Long = 0,
    /** Guests welcomed to the den so far. */
    val visits: Int = 0,
    /** The book the visit card recommends (#140): its id, 0 for none, -1 for not chosen yet (the best rated then). */
    val visitBook: Long = -1,
    /** Achievements earned, "ID|yyyy-mm-dd" each. */
    val earned: Set<String> = emptySet(),
    /** What was already earned when achievements arrived has been written down without fanfare. */
    val featsInit: Boolean = false,
) {
    /** Achievement ids earned, with the day each was. */
    val earnedDays: Map<String, String> get() = earned.associate { it.substringBefore('|') to it.substringAfter('|', "") }
    val guardedDays: Set<java.time.LocalDate> get() = guarded.mapNotNull { runCatching { java.time.LocalDate.parse(it) }.getOrNull() }.toSet()
}

class SettingsStore(context: Context) {
    private val store = context.applicationContext.dataStore

    val settings: Flow<Settings> = store.data.map { it.read() }

    private fun Preferences.read() = Settings(
        theme = this[THEME]?.let { t -> runCatching { ThemeMode.valueOf(t) }.getOrNull() } ?: ThemeMode.SYSTEM,
        onboarded = this[ONBOARDED] ?: false,
        name = this[NAME] ?: "",
        dailyGoal = this[DAILY_GOAL] ?: 20,
        candleMin = this[CANDLE_MIN] ?: 30,
        ambience = this[AMBIENCE]?.let { a -> runCatching { Ambience.valueOf(a) }.getOrNull() } ?: Ambience.FIRE,
        candleBell = this[CANDLE_BELL] ?: true,
        trust = this[TRUST] ?: false,
        candleLoud = this[CANDLE_LOUD] ?: false,
        pageSound = this[PAGE_SOUND] ?: true,
        haptics = this[HAPTICS] ?: true,
        stillDim = this[STILL_DIM] ?: true,
        classicArt = this[CLASSIC_ART] ?: false,
        remindAt = this[REMIND_AT] ?: -1,
        ritual = (this[R_BOOK] ?: 0L).takeIf { it > 0 }?.let {
            Ritual(it, this[R_START] ?: 0L, this[R_FROM] ?: 0, this[R_PAGE] ?: 0, this[R_STILL] ?: 0L, this[R_LISTEN] ?: false, this[R_RANG] ?: false, this[R_SLEEP] ?: 0L, this[R_PAUSED_AT] ?: 0L, this[R_PAUSED_MS] ?: 0L, this[R_STOPPED_AT] ?: 0L)
        },
        seenUnlocks = this[SEEN_UNLOCKS] ?: emptySet(),
        seenStages = this[SEEN_STAGES] ?: emptySet(),
        seenEggs = this[SEEN_EGGS] ?: emptySet(),
        claimed = this[CLAIMED] ?: emptySet(),
        spent = this[SPENT] ?: 0,
        owned = this[OWNED] ?: emptySet(),
        placed = this[PLACED] ?: emptySet(),
        denMoves = this[DEN_MOVES] ?: emptySet(),
        yearGoal = this[YEAR_GOAL] ?: 0,
        pagesAtEnd = this[PAGES_AT_END] ?: false,
        shelves = (this[SHELVES] ?: "").split('\n').filter { it.isNotBlank() },
        candles = this[CANDLES] ?: 0,
        guarded = this[GUARDED] ?: emptySet(),
        burnedNews = this[BURNED_NEWS] ?: emptySet(),
        dreamDay = this[DREAM_DAY] ?: "",
        dreams = this[DREAMS] ?: emptySet(),
        guest = this[GUEST] ?: "",
        guestUntil = this[GUEST_UNTIL] ?: 0L,
        gifts = this[GIFTS] ?: emptySet(),
        genres = (this[GENRES] ?: "").split('\n').mapNotNull { app.familiar.domain.OwnGenre.decode(it) },
        shelfSort = this[SHELF_SORT] ?: "",
        shelfStart = this[SHELF_START] ?: "",
        shelfList = this[SHELF_LIST] ?: false,
        shelfSpines = this[SHELF_SPINES] ?: false,
        shelfViews = (this[SHELF_VIEWS] ?: emptySet()).filter { '|' in it }.associate { it.substringBeforeLast('|') to it.substringAfterLast('|') },
        shelfWood = this[SHELF_WOOD] ?: "",
        shelfTrim = this[SHELF_TRIM] ?: "",
        shelfDecor = this[SHELF_DECOR] ?: "",
        shelfScenes = this[SHELF_SCENES] ?: emptySet(),
        shelfImages = this[SHELF_IMAGES] ?: emptySet(),
        shelfTexture = this[SHELF_TEXTURE] ?: "",
        shelfWall = this[SHELF_WALL] ?: "",
        shelfOptions = (this[SHELF_OPTIONS] ?: emptySet()).filter { '|' in it }.associate { it.substringBefore('|') to it.substringAfter('|') },
        shelfScale = this[SHELF_SCALE] ?: 100,
        shelfZoom = (this[SHELF_ZOOM] ?: 100).coerceIn(40, 125),
        shelfEven = this[SHELF_EVEN] ?: false,
        shelfBreaks = this[SHELF_BREAKS] ?: emptySet(),
        treeYear = this[TREE_YEAR] ?: false,
        backdrop = this[BACKDROP] ?: "",
        backdropStamp = this[BACKDROP_STAMP] ?: 0L,
        companion = this[COMPANION] ?: 0L,
        visits = this[VISITS] ?: 0,
        visitBook = this[VISIT_BOOK] ?: -1L,
        earned = this[EARNED] ?: emptySet(),
        featsInit = this[FEATS_INIT] ?: false,
    )

    suspend fun now(): Settings = settings.first()

    /**
     * Every stored setting for the backup, each as {t: its type, v: its value}: the den's things, candles, shelves,
     * genres and the rest. A sitting in progress stays out: it belongs to this phone and this moment.
     */
    suspend fun export(): org.json.JSONObject = org.json.JSONObject().apply {
        store.data.first().asMap().forEach { (k, v) ->
            if (k.name.startsWith("ritual_")) return@forEach
            when (v) {
                is Boolean -> put(k.name, org.json.JSONObject().put("t", "b").put("v", v))
                is Int -> put(k.name, org.json.JSONObject().put("t", "i").put("v", v))
                is Long -> put(k.name, org.json.JSONObject().put("t", "l").put("v", v))
                is String -> put(k.name, org.json.JSONObject().put("t", "s").put("v", v))
                is Set<*> -> put(k.name, org.json.JSONObject().put("t", "ss").put("v", org.json.JSONArray(v.map { it.toString() })))
            }
        }
    }

    /** Replaces the settings with a backup's ([export]); what can't be read is skipped, and any sitting in progress ends. */
    suspend fun import(o: org.json.JSONObject) {
        store.edit {
            it.clear()
            for (name in o.keys()) {
                if (name.startsWith("ritual_")) continue
                val e = o.optJSONObject(name) ?: continue
                runCatching {
                    when (e.optString("t")) {
                        "b" -> it[booleanPreferencesKey(name)] = e.getBoolean("v")
                        "i" -> it[intPreferencesKey(name)] = e.getInt("v")
                        "l" -> it[longPreferencesKey(name)] = e.getLong("v")
                        "s" -> it[stringPreferencesKey(name)] = e.getString("v")
                        "ss" -> it[stringSetPreferencesKey(name)] = e.getJSONArray("v").let { a -> (0 until a.length()).map { i -> a.getString(i) }.toSet() }
                    }
                }
            }
            it[ONBOARDED] = true
        }
    }

    suspend fun update(change: (Settings) -> Settings) {
        store.edit {
            val s = change(it.read())
            it[THEME] = s.theme.name
            it[ONBOARDED] = s.onboarded
            it[NAME] = s.name
            it[DAILY_GOAL] = s.dailyGoal
            it[CANDLE_MIN] = s.candleMin
            it[AMBIENCE] = s.ambience.name
            it[CANDLE_BELL] = s.candleBell
            it[TRUST] = s.trust
            it[CANDLE_LOUD] = s.candleLoud
            it[PAGE_SOUND] = s.pageSound
            it[HAPTICS] = s.haptics
            it[STILL_DIM] = s.stillDim
            it[CLASSIC_ART] = s.classicArt
            it[REMIND_AT] = s.remindAt
            val r = s.ritual
            it[R_BOOK] = r?.bookId ?: 0L
            it[R_START] = r?.start ?: 0L
            it[R_FROM] = r?.fromPage ?: 0
            it[R_PAGE] = r?.page ?: 0
            it[R_STILL] = r?.stillMs ?: 0L
            it[R_LISTEN] = r?.listen ?: false
            it[R_RANG] = r?.rang ?: false
            it[R_STOPPED_AT] = r?.stoppedAt ?: 0L
            it[R_SLEEP] = r?.sleepAt ?: 0L
            it[R_PAUSED_AT] = r?.pausedAt ?: 0L
            it[R_PAUSED_MS] = r?.pausedMs ?: 0L
            it[SEEN_UNLOCKS] = s.seenUnlocks
            it[SEEN_STAGES] = s.seenStages
            it[SEEN_EGGS] = s.seenEggs
            it[CLAIMED] = s.claimed
            it[SPENT] = s.spent
            it[OWNED] = s.owned
            it[PLACED] = s.placed
            it[DEN_MOVES] = s.denMoves
            it[YEAR_GOAL] = s.yearGoal
            it[PAGES_AT_END] = s.pagesAtEnd
            it[SHELVES] = s.shelves.joinToString("\n")
            it[CANDLES] = s.candles
            it[GUARDED] = s.guarded
            it[BURNED_NEWS] = s.burnedNews
            it[DREAM_DAY] = s.dreamDay
            it[DREAMS] = s.dreams
            it[GUEST] = s.guest
            it[GUEST_UNTIL] = s.guestUntil
            it[GIFTS] = s.gifts
            it[GENRES] = s.genres.joinToString("\n") { g -> g.encode() }
            it[SHELF_SORT] = s.shelfSort
            it[SHELF_START] = s.shelfStart
            it[SHELF_LIST] = s.shelfList
            it[SHELF_SPINES] = s.shelfSpines
            it[SHELF_VIEWS] = s.shelfViews.map { (k, v) -> "$k|$v" }.toSet()
            it[SHELF_WOOD] = s.shelfWood
            it[SHELF_TRIM] = s.shelfTrim
            it[SHELF_DECOR] = s.shelfDecor
            it[SHELF_SCENES] = s.shelfScenes
            it[SHELF_IMAGES] = s.shelfImages
            it[SHELF_TEXTURE] = s.shelfTexture
            it[SHELF_WALL] = s.shelfWall
            it[SHELF_OPTIONS] = s.shelfOptions.map { (k, v) -> "$k|$v" }.toSet()
            it[SHELF_SCALE] = s.shelfScale
            it[SHELF_ZOOM] = s.shelfZoom
            it[SHELF_EVEN] = s.shelfEven
            it[SHELF_BREAKS] = s.shelfBreaks
            it[TREE_YEAR] = s.treeYear
            it[BACKDROP] = s.backdrop
            it[BACKDROP_STAMP] = s.backdropStamp
            it[COMPANION] = s.companion
            it[VISITS] = s.visits
            it[VISIT_BOOK] = s.visitBook
            it[EARNED] = s.earned
            it[FEATS_INIT] = s.featsInit
        }
    }

    private companion object {
        val THEME = stringPreferencesKey("theme")
        val ONBOARDED = booleanPreferencesKey("onboarded")
        val NAME = stringPreferencesKey("name")
        val DAILY_GOAL = intPreferencesKey("daily_goal")
        val CANDLE_MIN = intPreferencesKey("candle_min")
        val AMBIENCE = stringPreferencesKey("ambience")
        val PAGE_SOUND = booleanPreferencesKey("page_sound")
        val CANDLE_BELL = booleanPreferencesKey("candle_bell")
        val TRUST = booleanPreferencesKey("trust")
        val CANDLE_LOUD = booleanPreferencesKey("candle_loud")
        val HAPTICS = booleanPreferencesKey("haptics")
        val STILL_DIM = booleanPreferencesKey("still_dim")
        val CLASSIC_ART = booleanPreferencesKey("classic_art")
        val REMIND_AT = intPreferencesKey("remind_at")
        val R_BOOK = longPreferencesKey("ritual_book")
        val R_START = longPreferencesKey("ritual_start")
        val R_FROM = intPreferencesKey("ritual_from")
        val R_PAGE = intPreferencesKey("ritual_page")
        val R_STILL = longPreferencesKey("ritual_still")
        val R_LISTEN = booleanPreferencesKey("ritual_listen")
        val R_RANG = booleanPreferencesKey("ritual_rang")
        val SEEN_UNLOCKS = stringSetPreferencesKey("seen_unlocks")
        val SEEN_STAGES = stringSetPreferencesKey("seen_stages")
        val SEEN_EGGS = stringSetPreferencesKey("seen_eggs")
        val CLAIMED = stringSetPreferencesKey("claimed")
        val SPENT = intPreferencesKey("spent")
        val OWNED = stringSetPreferencesKey("owned")
        val PLACED = stringSetPreferencesKey("placed")
        val DEN_MOVES = stringSetPreferencesKey("den_moves")
        val YEAR_GOAL = intPreferencesKey("year_goal")
        val PAGES_AT_END = booleanPreferencesKey("pages_at_end")
        val SHELVES = stringPreferencesKey("shelves")
        val CANDLES = intPreferencesKey("candles")
        val GUARDED = stringSetPreferencesKey("guarded")
        val BURNED_NEWS = stringSetPreferencesKey("burned_news")
        val DREAM_DAY = stringPreferencesKey("dream_day")
        val DREAMS = stringSetPreferencesKey("dreams")
        val GUEST = stringPreferencesKey("guest")
        val GUEST_UNTIL = longPreferencesKey("guest_until")
        val GIFTS = stringSetPreferencesKey("gifts")
        val GENRES = stringPreferencesKey("genres")
        val SHELF_SORT = stringPreferencesKey("shelf_sort")
        val SHELF_START = stringPreferencesKey("shelf_start")
        val SHELF_LIST = booleanPreferencesKey("shelf_list")
        val SHELF_SPINES = booleanPreferencesKey("shelf_spines")
        val SHELF_VIEWS = stringSetPreferencesKey("shelf_views")
        val SHELF_WOOD = stringPreferencesKey("shelf_wood")
        val SHELF_TRIM = stringPreferencesKey("shelf_trim")
        val SHELF_DECOR = stringPreferencesKey("shelf_decor")
        val SHELF_SCENES = stringSetPreferencesKey("shelf_scenes")
        val SHELF_IMAGES = stringSetPreferencesKey("shelf_images")
        val SHELF_TEXTURE = stringPreferencesKey("shelf_texture")
        val SHELF_WALL = stringPreferencesKey("shelf_wall")
        val SHELF_OPTIONS = stringSetPreferencesKey("shelf_options")
        val SHELF_SCALE = intPreferencesKey("shelf_scale")
        val SHELF_ZOOM = intPreferencesKey("shelf_zoom")
        val SHELF_EVEN = booleanPreferencesKey("shelf_even")
        val SHELF_BREAKS = stringSetPreferencesKey("shelf_breaks")
        val TREE_YEAR = booleanPreferencesKey("tree_year")
        val BACKDROP = stringPreferencesKey("backdrop")
        val BACKDROP_STAMP = longPreferencesKey("backdrop_stamp")
        val R_STOPPED_AT = longPreferencesKey("ritual_stopped_at")
        val R_SLEEP = longPreferencesKey("ritual_sleep")
        val R_PAUSED_AT = longPreferencesKey("ritual_paused_at")
        val R_PAUSED_MS = longPreferencesKey("ritual_paused_ms")
        val COMPANION = longPreferencesKey("companion")
        val VISITS = intPreferencesKey("visits")
        val VISIT_BOOK = longPreferencesKey("visit_book")
        val EARNED = stringSetPreferencesKey("earned")
        val FEATS_INIT = booleanPreferencesKey("feats_init")
    }
}
