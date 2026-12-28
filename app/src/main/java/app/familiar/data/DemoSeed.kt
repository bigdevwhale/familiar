package app.familiar.data

import app.familiar.domain.Genre
import app.familiar.domain.Species
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.random.Random

/** Made-up history for screenshots (`-Pdemo` builds only): ten weeks of evenings with books. */
object DemoSeed {
    private class B(
        val en: String, val ru: String, val authorEn: String, val authorRu: String, val pages: Int, val genre: Genre, val coverId: Long = 0,
        val seriesEn: String = "", val seriesRu: String = "", val volume: Int? = null, val subEn: String = "", val subRu: String = "",
        /** A Russian edition's cover on FantLab, for the Russian screenshots. */
        val ruCover: Long = 0,
    )

    private val done = listOf(
        B("The Hobbit", "Хоббит", "J. R. R. Tolkien", "Дж. Р. Р. Толкин", 310, Genre.FANTASY, 14627509, subEn = "Fairy-tale fantasy", subRu = "Сказочное фэнтези", ruCover = 46763),
        B("A Study in Scarlet", "Этюд в багровых тонах", "Arthur Conan Doyle", "Артур Конан Дойл", 162, Genre.MYSTERY, 13405534, "Sherlock Holmes", "Шерлок Холмс", 1, "Classic detective", "Классический детектив", ruCover = 66105),
        B("Murder on the Orient Express", "Убийство в «Восточном экспрессе»", "Agatha Christie", "Агата Кристи", 256, Genre.MYSTERY, 11100465, subEn = "Cosy crime", subRu = "Уютный детектив", ruCover = 390280),
        B("Dracula", "Дракула", "Bram Stoker", "Брэм Стокер", 418, Genre.HORROR, 12216503, ruCover = 42497),
        B("Pride and Prejudice", "Гордость и предубеждение", "Jane Austen", "Джейн Остин", 432, Genre.ROMANCE, 14348537, ruCover = 168760),
        B("Dune", "Дюна", "Frank Herbert", "Фрэнк Герберт", 612, Genre.SCIFI, 11481354, ruCover = 8300),
        B("The Master and Margarita", "Мастер и Маргарита", "Mikhail Bulgakov", "Михаил Булгаков", 480, Genre.CLASSIC, 12947486, ruCover = 31603),
        B("Sapiens", "Sapiens", "Yuval Noah Harari", "Юваль Ной Харари", 498, Genre.NONFICTION, 8634250, ruCover = 188514),
    )
    private val reading = listOf(
        B("The Adventures of Sherlock Holmes", "Приключения Шерлока Холмса", "Arthur Conan Doyle", "Артур Конан Дойл", 307, Genre.MYSTERY, 6717853, "Sherlock Holmes", "Шерлок Холмс", 2, ruCover = 54244),
        B("The Name of the Wind", "Имя ветра", "Patrick Rothfuss", "Патрик Ротфусс", 662, Genre.FANTASY, 11480483, "The Kingkiller Chronicle", "Хроника убийцы короля", 1, "Epic fantasy", "Эпическое фэнтези", ruCover = 314902),
    )
    private val want = listOf(
        B("The Three Musketeers", "Три мушкетёра", "Alexandre Dumas", "Александр Дюма", 704, Genre.ADVENTURE, 11929973, ruCover = 46788),
        B("The Wise Man's Fear", "Страхи мудреца", "Patrick Rothfuss", "Патрик Ротфусс", 1008, Genre.FANTASY, 12518396, "The Kingkiller Chronicle", "Хроника убийцы короля", 2, "Epic fantasy", "Эпическое фэнтези", ruCover = 95063),
        B("A Wizard of Earthsea", "Волшебник Земноморья", "Ursula K. Le Guin", "Урсула Ле Гуин", 264, Genre.FANTASY, 13617691, ruCover = 91317),
        B("SPQR", "SPQR", "Mary Beard", "Мэри Бирд", 608, Genre.HISTORY, 7418788, ruCover = 344697),
    )

    suspend fun seedIfEmpty(db: FamiliarDatabase, settings: SettingsStore) {
        val dao = db.dao()
        if (dao.pets().isNotEmpty()) return
        val ru = app.familiar.BuildConfig.DEMO_LANG.ifEmpty { Locale.getDefault().language } == "ru"
        val zone = ZoneId.systemDefault()
        // With `-Pdemoidle` the whole history ends that many days ago: nothing read since.
        val today = LocalDate.now(zone).minusDays(app.familiar.BuildConfig.DEMO_IDLE.toLong())
        val rnd = Random(7)
        val start = today.minusDays(74)
        fun at(d: LocalDate, h: Int, m: Int) = d.atTime(h, m).atZone(zone).toInstant().toEpochMilli()

        val fox = dao.insertPet(Pet(species = Species.KITSUNE.name, name = if (ru) "Юзу" else "Yuzu", joined = at(start, 20, 0), active = true, trait = app.familiar.domain.Trait.CURIOUS.name))
        suspend fun insert(b: B, shelf: Shelf, added: LocalDate) = dao.insertBook(
            Book(title = if (ru) b.ru else b.en, author = if (ru) b.authorRu else b.authorEn, pages = b.pages, genre = b.genre.name, shelf = shelf.name, added = at(added, 19, 0),
                cover = when {
                    app.familiar.BuildConfig.DRAWN_COVERS -> ""
                    ru && b.ruCover > 0 -> "https://fantlab.ru/images/editions/big/${b.ruCover}"
                    b.coverId > 0 -> "https://covers.openlibrary.org/b/id/${b.coverId}-L.jpg"
                    else -> ""
                },
                series = if (ru) b.seriesRu else b.seriesEn, volume = b.volume, sub = if (ru) b.subRu else b.subEn),
        )
        want.forEachIndexed { i, b -> insert(b, Shelf.WANT, start.plusDays(i * 9L)) }

        // Pages a day that bring the last book to about page 420 today.
        val mean = (done.sumOf { it.pages } + 120 + 420) / (74 * 0.88f)
        var day = start
        val order = done + reading
        var moth = 0L
        for ((i, b) in order.withIndex()) {
            val id = insert(b, Shelf.READING, day)
            // Sherlock is put aside at page 120; the last book is read up to today.
            val stopAt = if (i == done.size) 120 else if (i == done.size + 1) b.pages - 1 else b.pages
            var page = 0
            while (page < stopAt && day <= today) {
                // A quiet day now and then.
                if (rnd.nextFloat() < 0.12f && day != today) { day = day.plusDays(1); continue }
                if (day == today.minusDays(9) && moth == 0L) {
                    moth = dao.insertPet(Pet(species = Species.MOTH.name, name = if (ru) "Луна" else "Luna", joined = at(day, 18, 0), trait = app.familiar.domain.Trait.SLEEPY.name))
                    dao.activate(moth)
                }
                if (day == today.minusDays(3) && moth != 0L) dao.activate(fox)
                // Mostly evenings, some late nights, a commute in the morning, a lunch break.
                val when_ = rnd.nextFloat()
                val h = when {
                    when_ < 0.12f -> 7 + rnd.nextInt(2)
                    when_ < 0.24f -> 12 + rnd.nextInt(2)
                    when_ < 0.48f -> 22 + rnd.nextInt(2)
                    else -> 19 + rnd.nextInt(3)
                }
                val read = (mean * (0.75f + rnd.nextFloat() * 0.5f)).toInt().coerceAtMost(stopAt - page)
                // A believable pace: 25 to 45 pages an hour, slower in heavier books.
                val perMinute = when (b.genre) {
                    Genre.CLASSIC, Genre.NONFICTION, Genre.HISTORY -> 0.45f
                    Genre.ROMANCE, Genre.MYSTERY -> 0.68f
                    else -> 0.58f
                } * (0.85f + rnd.nextFloat() * 0.3f)
                // Many evenings are split: a chapter on the way in the morning, the rest at home.
                val early = if (h >= 17 && read > 20 && rnd.nextFloat() < 0.5f) (read * (0.3f + rnd.nextFloat() * 0.2f)).toInt() else 0
                for ((pages, hour) in listOf(early to 7 + rnd.nextInt(2), read - early to h)) {
                    if (pages <= 0) continue
                    val minutes = (pages / perMinute).toInt().coerceAtLeast(10)
                    val s = at(day, hour, rnd.nextInt(50))
                    Library.sit(
                        dao, dao.book(id)!!, page, page + pages, s, s + minutes * 60_000L, timed = rnd.nextFloat() < 0.8f,
                        stillSec = if (rnd.nextFloat() < 0.4f) minutes * 40 else 0, zone = zone,
                    )
                    page += pages
                }
                day = day.plusDays(1)
            }
        }
        dao.activate(fox)
        // Grown, with the last stage still ahead.
        // Grown in the sage form: gold, the closest to its own orange on the store pictures.
        dao.pets().first { it.id == fox }.let { dao.updatePet(it.copy(mana = 3150, form = app.familiar.domain.Form.SAGE.name)) }
        // The whole bestiary met, at every stage, so every familiar can be looked at.
        val traits = app.familiar.domain.Trait.entries
        // Their mana is counted as spent, so the den's sparks stay what one familiar's reading earned.
        var met = 0
        listOf(
            Triple(Species.MIMIC, "Сундучок" to "Chesty", 4400), Triple(Species.SLIME, "Желе" to "Jelly", 1500),
            Triple(Species.DRAGON, "Искра" to "Ember", 650), Triple(Species.PHOENIX, "Уголёк" to "Cinder", 4200),
            Triple(Species.GRIFFIN, "Перо" to "Quill", 1300), Triple(Species.OWLBEAR, "Профессор" to "Professor", 4600),
            Triple(Species.TANUKI, "Листик" to "Leaf", 380), Triple(Species.SPROUT, "Корешок" to "Rootlet", 90),
            Triple(Species.WYRM, "Закладка" to "Bookmark", 1250), Triple(Species.CHIMERA, "Лоскут" to "Patch", 700),
            Triple(Species.MAGPIE, "Блёстка" to "Glint", 4100),
            Triple(Species.HYDRA, "Трёшка" to "Trio", 1400), Triple(Species.BAYUN, "Баюн" to "Lullaby", 4300),
            Triple(Species.SNAIL, "Улиточка" to "Shelly", 700), Triple(Species.SALAMANDER, "Угли" to "Embers", 1300),
            Triple(Species.AUTOMATON, "Винтик" to "Cog", 4500), Triple(Species.PIXIE, "Фиалка" to "Violet", 1200),
            Triple(Species.RAVEN, "Чернила" to "Inky", 650), Triple(Species.SPHINX, "Загадка" to "Riddle", 4400),
            Triple(Species.OWLET, "Почтальон" to "Postie", 300),
            Triple(Species.WISP, "Искорка" to "Flicker", 4200), Triple(Species.LOVEBIRDS, "Чик и Чирик" to "Pip & Peep", 1300),
            Triple(Species.FERRET, "Шерлок" to "Sherlock", 4400), Triple(Species.KRAKEN, "Капитан" to "Captain", 1250),
            Triple(Species.HARE, "Пулька" to "Dash", 600), Triple(Species.SLOTH, "Соня" to "Snooze", 4100),
            Triple(Species.TOAD, "Мадам Ква" to "Madame Croak", 1400), Triple(Species.MOUSE, "Летописец" to "Scribe", 4300),
            Triple(Species.RACCOON, "Шнырь" to "Rummage", 700), Triple(Species.MYNA, "Полиглот" to "Polyglot", 1200),
            Triple(Species.YETI, "Снежок" to "Snowball", 4500), Triple(Species.TORTOISE, "Мудрец" to "Sage", 350),
            Triple(Species.CHAMELEON, "Гамлет" to "Hamlet", 4300), Triple(Species.SPIDER, "Пряха" to "Spinner", 1300),
            Triple(Species.BUMBLEBEE, "Медок" to "Honey", 650), Triple(Species.BOWERBIRD, "Бусинка" to "Bead", 4200),
            Triple(Species.WEREWOLF, "Лунный" to "Moony", 1250), Triple(Species.BAT, "Сумерка" to "Dusky", 4400),
            Triple(Species.JUMPER, "Клякса" to "Inkblot", 1300),
        ).also { extra -> met = extra.sumOf { it.third } }.forEachIndexed { i, (sp, names, mana) ->
            dao.insertPet(Pet(species = sp.name, name = if (ru) names.first else names.second, joined = at(start.plusDays(i * 6L), 20, 0), mana = mana, trait = traits[i % traits.size].name))
        }
        Library.settleForms(dao)
        dao.insertPet(Pet(species = Species.GHOST.name, name = if (ru) "Шуршик" else "Rustle", joined = at(today.minusDays(5), 21, 0), mana = 420, trait = app.familiar.domain.Trait.BRAVE.name))
        // The whole casket found, so every trinket can be looked at.
        val finds = app.familiar.domain.Trinket.entries.map { it.name }
        finds.forEachIndexed { i, k -> dao.insertFind(Find(kind = k, at = at(start.plusDays(i * 74L / finds.size), 21, 0), petId = fox)) }
        // Lines copied out of the books, for the album of quotes.
        val byTitle = dao.books().associateBy { it.title }
        listOf(
            Triple("The Hobbit" to "Хоббит", "Not all those who wander are lost." to "Не все, кто странствует, потерялись.", 0),
            Triple("The Master and Margarita" to "Мастер и Маргарита", "Manuscripts don't burn." to "Рукописи не горят.", 287),
            Triple("Dune" to "Дюна", "Fear is the mind-killer." to "Страх убивает разум.", 8),
            Triple("The Name of the Wind" to "Имя ветра", "It's the questions we can't answer that teach us the most." to "Больше всего нас учат вопросы, на которые мы не можем ответить.", 412),
            Triple("Pride and Prejudice" to "Гордость и предубеждение", "I declare after all there is no enjoyment like reading!" to "Право же, нет на свете удовольствия выше чтения!", 52),
        ).forEachIndexed { i, (t, q, page) ->
            val book = byTitle[if (ru) t.second else t.first] ?: return@forEachIndexed
            dao.insertQuote(Quote(bookId = book.id, text = if (ru) q.second else q.first, page = page, at = at(today.minusDays(30L - i * 6), 21, 10)))
        }
        // The cast of the book being read, with their bonds (#146).
        byTitle[if (ru) "Имя ветра" else "The Name of the Wind"]?.let { wind ->
            fun who(en: String, rus: String, about: Pair<String, String>, role: String, d: Int) =
                Person(bookId = wind.id, name = if (ru) rus else en, about = if (ru) about.second else about.first, role = role, at = at(today.minusDays(d.toLong()), 21, 0))
            val ids = listOf(
                who("Kvothe", "Квоут", "Red hair, a lute, too clever for his own good. Tells his story at the Waystone inn." to "Рыжий, с лютней, слишком умён себе во вред. Рассказывает свою историю в трактире «Путеводный камень».", "HERO", 6),
                who("Denna", "Денна", "Comes and goes like the wind. Never the same name twice." to "Приходит и уходит, как ветер. Ни разу не назвалась одним именем дважды.", "MYSTERY", 5),
                who("Simmon", "Симмон", "A friend at the University, writes bad poems." to "Друг по Университету, пишет плохие стихи.", "ALLY", 5),
                who("Ambrose", "Амброз", "A rich noble's son and Kvothe's sworn foe." to "Сын богатого вельможи и заклятый враг Квоута.", "VILLAIN", 4),
                who("Elodin", "Элодин", "The Master Namer. Mad, or pretends to be." to "Магистр имён. Безумен – или притворяется.", "SIDE", 3),
            ).map { dao.insertCharacter(it) }
            listOf(Triple(0, 1, "LOVE"), Triple(0, 2, "FRIEND"), Triple(3, 0, "ENEMY"), Triple(4, 0, "MENTOR")).forEach { (a, b, k) ->
                dao.insertBond(Bond(bookId = wind.id, fromId = ids[a], toId = ids[b], kind = k, label = if (k == "MENTOR") (if (ru) "учитель" else "teacher") else ""))
            }
        }
        // A big cast, for the wide map (#172), and a bond in the reader's own words with its glyph (#167).
        byTitle[if (ru) "Дюна" else "Dune"]?.let { dune ->
            val names = listOf(
                "Paul" to "Пол", "Jessica" to "Джессика", "Leto" to "Лето", "Chani" to "Чани", "Stilgar" to "Стилгар", "Gurney" to "Гурни", "Duncan" to "Дункан", "Thufir" to "Туфир",
                "Yueh" to "Юэ", "Baron" to "Барон", "Feyd" to "Фейд", "Rabban" to "Раббан", "Piter" to "Питер", "Shaddam" to "Шаддам", "Irulan" to "Ирулан", "Kynes" to "Кайнс",
            )
            val roles = mapOf(0 to "HERO", 3 to "ALLY", 4 to "ALLY", 9 to "VILLAIN", 10 to "VILLAIN", 8 to "MYSTERY")
            val ids = names.mapIndexed { i, (en, rus) -> dao.insertCharacter(Person(bookId = dune.id, name = if (ru) rus else en, role = roles[i].orEmpty(), at = at(today.minusDays(40), 20, i))) }
            fun tie(a: Int, b: Int, kind: String, mutual: Boolean = false, own: Pair<String, String>? = null, icon: String = "", argb: Long = 0) =
                Bond(bookId = dune.id, fromId = ids[a], toId = ids[b], kind = kind, mutual = mutual, label = own?.let { if (ru) it.second else it.first }.orEmpty(), icon = icon, argb = argb)
            val arms = "comrades in arms" to "соратники"
            listOf(
                tie(0, 1, "FAMILY", true), tie(0, 2, "FAMILY", true), tie(1, 2, "LOVE", true), tie(0, 3, "LOVE", true), tie(3, 4, "FAMILY", true), tie(4, 0, "ALLY", true),
                tie(5, 0, "MENTOR"), tie(6, 0, "MENTOR"), tie(5, 6, "OTHER", true, arms, "MEDAL", 0xFF5B82D6), tie(6, 7, "OTHER", true, arms, "MEDAL", 0xFF5B82D6),
                tie(8, 2, "ENEMY"), tie(9, 2, "ENEMY", true), tie(9, 10, "FAMILY", true), tie(9, 11, "FAMILY", true), tie(12, 9, "ALLY"), tie(10, 0, "RIVAL", true),
                tie(13, 14, "FAMILY", true), tie(13, 9, "ALLY", true), tie(15, 3, "FAMILY", true), tie(15, 4, "FRIEND", true),
            ).forEach { dao.insertBond(it) }
        }
        // Ratings on the finished ones.
        dao.books().filter { it.shelfOf == Shelf.DONE }.forEachIndexed { i, b -> dao.updateBook(b.copy(rating = listOf(10, 7, 10, 10, 8, 10, 8)[i % 7])) }
        // Every piece bought, so each can be put in the den; these seven stand in it.
        val den = listOf(app.familiar.domain.Item.WINDOW_MOON, app.familiar.domain.Item.BOOKSHELF, app.familiar.domain.Item.RUG_RED, app.familiar.domain.Item.FIREPLACE, app.familiar.domain.Item.FIREFLIES, app.familiar.domain.Item.MUSHROOMS, app.familiar.domain.Item.YARN, app.familiar.domain.Item.DREAMCATCHER)
        val pets = dao.pets()
        settings.update {
            it.copy(
                onboarded = true, name = if (ru) "Мира" else "Mira", remindAt = 21 * 60, theme = ThemeMode.DARK,
                owned = app.familiar.domain.Item.entries.map { d -> d.name }.toSet(), placed = den.map { d -> d.name }.toSet(), spent = den.sumOf { d -> d.price } + met, yearGoal = 12, dailyGoal = 30,
                seenUnlocks = Species.entries.map { s -> s.name }.toSet(),
                seenStages = pets.flatMap { p -> app.familiar.domain.Stage.entries.map { st -> "${p.id}:${st.name}" } }.toSet(),
                candles = 1,
                // The moth keeps the fox company in the den.
                companion = moth,
                // Every dream already dreamt, so the whole album can be looked at.
                dreams = Genre.entries.map { g -> g.name }.toSet(),
                // A friend's tanuki staying the day, with a book to recommend.
                guest = app.familiar.domain.Visit(
                    Species.TANUKI, if (ru) "Моти" else "Mochi", 900, false, app.familiar.domain.Form.NONE, app.familiar.domain.Trait.PLAYFUL, if (ru) "Аня" else "Anna",
                    if (ru) "Пикник на обочине" else "Roadside Picnic", if (ru) "Аркадий и Борис Стругацкие" else "Arkady and Boris Strugatsky", Genre.SCIFI,
                ).encode(),
                guestUntil = System.currentTimeMillis() + 20 * 3_600_000L,
            )
        }
    }
}
