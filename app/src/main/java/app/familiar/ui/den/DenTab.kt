package app.familiar.ui.den

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.horizontalScroll
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Chair
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.familiar.R
import app.familiar.container
import app.familiar.content.Lines
import app.familiar.data.Book
import app.familiar.data.Shelf
import app.familiar.domain.Den
import app.familiar.domain.Dreams
import app.familiar.domain.Form
import app.familiar.domain.Genre
import app.familiar.domain.Item
import app.familiar.domain.Nudge
import app.familiar.domain.Season
import app.familiar.domain.Species
import app.familiar.domain.Stage
import app.familiar.domain.Trait
import app.familiar.domain.Trinket
import app.familiar.ui.FamiliarData
import app.familiar.ui.Go
import app.familiar.ui.Tab
import app.familiar.ui.components.Bar
import app.familiar.ui.components.BookCover
import app.familiar.ui.components.CelebrateDialog
import app.familiar.ui.components.DenScene
import app.familiar.ui.components.DreamArt
import app.familiar.ui.components.FamiliarArt
import app.familiar.ui.components.SectionTitle
import app.familiar.ui.components.PrimaryButton
import app.familiar.ui.components.SoftButton
import app.familiar.ui.components.TrinketArt
import app.familiar.ui.components.UCard
import app.familiar.ui.components.rememberNow
import app.familiar.ui.dateShort
import app.familiar.ui.days
import app.familiar.ui.formName
import app.familiar.ui.locale
import app.familiar.ui.nudgeText
import app.familiar.ui.pix.Room
import app.familiar.ui.seasonName
import app.familiar.ui.speciesName
import app.familiar.ui.stageName
import app.familiar.ui.ageName
import app.familiar.ui.theme.U
import app.familiar.ui.theme.UType
import app.familiar.ui.trinketName
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.ZoneId

@Composable
fun DenTab(data: FamiliarData, go: Go, onTab: (Tab) -> Unit) {
    val context = LocalContext.current
    val s = data.stats
    val pet = data.pet
    val sp = data.species
    val trait = data.trait
    val container = context.container
    var dreaming by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).padding(bottom = 24.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                val h = LocalTime.now().hour
                val hello = stringResource(
                    when (h) { in 5..11 -> R.string.hello_morning; in 12..17 -> R.string.hello_day; in 18..22 -> R.string.hello_evening; else -> R.string.hello_night }
                )
                Text((if (data.settings.name.isBlank()) hello else "$hello, ${data.settings.name}").uppercase(), style = UType.Eyebrow)
                Text(pet?.name ?: stringResource(R.string.app_name), style = UType.Display)
            }
            if (s.streak > 0) Row(
                Modifier.clip(U.RSm).background(U.c.emberSoft).padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.LocalFireDepartment, stringResource(R.string.streak_line, days(s.streak)), tint = U.c.ember, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(s.streak.toString(), style = UType.Strong.copy(color = U.c.ember))
            }
            if (pet != null) {
                IconButton(onClick = { go.share(app.familiar.ui.share.Cards.Kind.DEN) }) { Icon(Icons.Rounded.Share, stringResource(R.string.share), tint = U.c.muted) }
            }
            IconButton(onClick = { go.settings() }) { Icon(Icons.Rounded.Settings, stringResource(R.string.settings), tint = U.c.muted) }
        }
        Spacer(Modifier.height(10.dp))
        val now = rememberNow(1000)
        // Moments that pass: purring after a stroke, a sleepy eye after a tap at night.
        var purrUntil by remember { mutableLongStateOf(0L) }
        var wokenUntil by remember { mutableLongStateOf(0L) }
        val hour = LocalTime.now().hour
        val night = hour < 6 || hour >= 20
        // A sleepy one goes to bed at eleven.
        // The demo build is for screenshots: its familiar stays awake whatever the hour.
        val bedtime = !app.familiar.BuildConfig.DEMO && if (trait == Trait.SLEEPY) hour < 6 || hour >= 23 else hour < 6
        val asleep = bedtime && now > wokenUntil && data.settings.ritual == null
        val purring = now < purrUntil
        // What it says is worked out first: a line about dozing closes its eyes too (#123).
        val seed = remember(data.now / 600_000) { (data.now / 600_000).toInt() }
        val l = locale()
        val line = if (pet != null && sp != null) when {
            purring -> Lines.line(l, sp, Lines.State.PURR, pet.name, seed)
            asleep -> Lines.line(l, sp, Lines.State.SLEEP, pet.name, seed)
            now < wokenUntil && bedtime -> Lines.line(l, sp, Lines.State.WOKEN, pet.name, seed)
            else -> speech(data, sp, pet.name, seed)
        } else ""
        val dozing = !purring && Lines.dozing(line)
        val look = data.look(sleeping = asleep || dozing)?.let { if (purring && !asleep) it.copy(happy = true) else it }
        val placed = data.settings.placed.mapNotNull { Item.of(it) }.toSet()
        val books = s.finished.map { Genre.of(it.genre).argb.toInt() }.takeLast(24)
        val dream = remember(data.readings, data.now / 600_000) { Dreams.of(data.readings, data.books, data.now, ZoneId.systemDefault()) }
            ?.takeIf { data.settings.dreamDay != s.today.toString() && pet != null && s.stage != Stage.EGG }
        // A dream goes into the album as soon as the cloud shows, not only once it is tapped:
        // otherwise a reader who never noticed the cloud kept an empty album.
        LaunchedEffect(dream) {
            val g = dream ?: return@LaunchedEffect
            if (g.name !in data.settings.dreams) container.settings.update { it.copy(dreams = it.dreams + g.name) }
        }
        // The room and what the familiar says are one card: its line is the caption under the picture.
        Column(Modifier.fillMaxWidth().clip(U.RXl).background(U.c.surface).border(1.dp, U.c.line, U.RXl)) {
        Box(Modifier.fillMaxWidth().aspectRatio(Room.W / Room.H.toFloat())) {
            if (look != null) DenScene(
                look, placed, books, night, Modifier.fillMaxSize(),
                season = data.season,
                guest = data.guestLook,
                // The companion sleeps when the familiar does, and purrs along when it is stroked.
                companion = data.companionLook(sleeping = asleep, happy = purring && !asleep),
                sky = app.familiar.domain.Sky.of(s.today),
                moves = data.moves,
                hops = if (trait == Trait.PLAYFUL) 2 else 1,
                stroke = if (trait == Trait.GRUMPY) 560f else 260f,
                onTap = { if (asleep || now < wokenUntil) wokenUntil = System.currentTimeMillis() + 8_000 },
                onStroke = { purrUntil = System.currentTimeMillis() + 2_500 },
            )
            // Up in the corner, across from the dream: along the floor it covered the familiar, and what the slime holds (#35).
            if (pet != null && sp != null) Row(Modifier.align(Alignment.TopStart).padding(10.dp)) {
                val form = Form.of(pet.form)
                Tag("${speciesName(sp)} · ${ageName(s.stage, pet.mana)}" + if (form != Form.NONE && s.stage >= Stage.ADULT) " · " + formName(form) else "")
            }
            // A thought bubble in the morning: what it dreamt of after last night's book.
            if (dream != null && !asleep) Box(
                Modifier.align(Alignment.TopEnd).padding(10.dp).width(96.dp).height(66.dp).clip(U.RMd).clickable { dreaming = true },
            ) { DreamArt(dream, Modifier.fillMaxSize()) }
        }
        if (pet != null && sp != null) {
            Text(
                line,
                style = UType.Body.copy(fontSize = 14.sp, textAlign = TextAlign.Center),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
        }
        // A familiar turning to stone matters more than anything else on the page: right under it.
        if (pet != null && s.stone > 0f) {
            Spacer(Modifier.height(10.dp))
            Notice(
                stringResource(if (sp == Species.PHOENIX) R.string.ash_title else R.string.stone_title),
                stringResource(if (sp == Species.PHOENIX) R.string.ash_text else R.string.stone_text, pet.name),
                U.c.accent,
            )
        }
        // How it's doing: growth and today's feeding, and the nearest little goal.
        if (pet != null) {
            Spacer(Modifier.height(10.dp))
            Vitals(data, go)
        }
        // With several books open, the card shows the one picked on it (the latest by default).
        var picked by rememberSaveable { mutableLongStateOf(-1L) }
        val book = data.reading.firstOrNull { it.id == picked } ?: data.reading.firstOrNull()
        val wanted = data.books.any { it.shelfOf == Shelf.WANT }
        Spacer(Modifier.height(10.dp))
        if (book != null) {
            UCard(onClick = { go.book(book.id) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BookCover(book, Modifier.width(54.dp).height(78.dp), small = true)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.now_reading).uppercase(), style = UType.Eyebrow)
                        Text(book.title, style = UType.Strong, maxLines = 2)
                        if (book.author.isNotBlank()) Text(book.author, style = UType.Muted, maxLines = 1)
                        Spacer(Modifier.height(6.dp))
                        if (book.pages > 0) Bar(book.fraction, color = U.c.accent, track = U.c.accentSoft)
                        Spacer(Modifier.height(4.dp))
                        Text(app.familiar.ui.progressLabel(book), style = UType.Small)
                    }
                }
                if (data.reading.size > 1) {
                    Spacer(Modifier.height(12.dp))
                    Text(stringResource(R.string.also_reading).uppercase(), style = UType.Eyebrow)
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        data.reading.forEach { b ->
                            val on = b.id == book.id
                            Box(
                                Modifier.width(34.dp).height(49.dp).clip(U.RSm)
                                    .border(if (on) 2.dp else 1.dp, if (on) U.c.accent else U.c.line, U.RSm)
                                    .clickable(onClickLabel = b.title) { picked = b.id }
                                    .padding(2.dp),
                            ) { BookCover(b, Modifier.fillMaxSize(), small = true, bare = true) }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                // Side by side, each as wide as its words need; one under the other when both don't fit (#31).
                val light = stringResource(R.string.ritual_start)
                val log = stringResource(R.string.log_short)
                val measurer = rememberTextMeasurer()
                val style = UType.Button
                androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val density = androidx.compose.ui.platform.LocalDensity.current
                    val needLight = with(density) { measurer.measure(light, style).size.width.toDp() } + 48.dp + 28.dp + 4.dp
                    val needLog = with(density) { measurer.measure(log, style).size.width.toDp() } + 32.dp + 27.dp + 4.dp
                    if (needLight + needLog + 8.dp <= maxWidth) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrimaryButton(light, { go.ritual(book.id) }, Modifier.weight(needLight.value), icon = Icons.Rounded.LocalFireDepartment)
                            SoftButton(log, { go.log(book.id) }, Modifier.weight(needLog.value).height(54.dp), icon = Icons.Rounded.Edit)
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrimaryButton(light, { go.ritual(book.id) }, Modifier.fillMaxWidth(), icon = Icons.Rounded.LocalFireDepartment)
                            SoftButton(log, { go.log(book.id) }, Modifier.fillMaxWidth(), icon = Icons.Rounded.Edit)
                        }
                    }
                }
                // Read and listened in turns (once the reader has listened to a paper book): the audio version straight away (#92).
                if (!book.audio && data.readings.any { it.listened }) {
                    Spacer(Modifier.height(8.dp))
                    SoftButton(stringResource(R.string.listen_start), { go.ritual(book.id, listen = true) }, Modifier.fillMaxWidth(), icon = Icons.Rounded.Headphones)
                }
            }
        } else {
            UCard {
                Text(stringResource(R.string.no_book_title), style = UType.Strong)
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.no_book_text), style = UType.Muted)
                Spacer(Modifier.height(12.dp))
                PrimaryButton(stringResource(R.string.book_add), { go.editBook() }, Modifier.fillMaxWidth(), icon = Icons.Rounded.Add)
                if (wanted) {
                    Spacer(Modifier.height(8.dp))
                    SoftButton(stringResource(R.string.lottery_short), { go.lottery() }, Modifier.fillMaxWidth(), color = U.c.gold, soft = U.c.goldSoft, icon = Icons.Rounded.Casino)
                    Spacer(Modifier.height(8.dp))
                    SoftButton(stringResource(R.string.from_shelf), { onTab(Tab.SHELF) }, Modifier.fillMaxWidth())
                }
            }
        }
        if (data.settings.burnedNews.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            val days = data.settings.burnedNews.sorted().mapNotNull { runCatching { java.time.LocalDate.parse(it) }.getOrNull() }
                .map { dateShort(it.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()) }
            Notice(
                stringResource(R.string.guard_burned_title), stringResource(R.string.guard_burned_text, days.joinToString(", ")), U.c.ember,
                onClose = { container.scope.launch { container.settings.update { it.copy(burnedNews = emptySet()) } } },
            )
        }
        data.guest?.let { g -> GuestCard(data, g) }
        if (data.season != Season.NONE) data.season.trinket?.let { t ->
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth().clip(U.RMd).background(U.c.goldSoft).clickable { go.casket() }.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TrinketArt(t, Modifier.size(32.dp), dim = t !in data.owned)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.season_title, seasonName(data.season)), style = UType.Small.copy(color = U.c.gold))
                    Text(stringResource(R.string.season_text, trinketName(t).lowercase(locale())), style = UType.Small.copy(color = U.c.ink))
                }
            }
        }
        if (pet != null && sp != null) {
            SectionTitle(stringResource(R.string.den_more))
            Rooms(data, go)
            NextFeat(data, go)
        }
    }
    if (dreaming && pet != null) {
        val g = Dreams.of(data.readings, data.books, System.currentTimeMillis(), ZoneId.systemDefault()) ?: Genre.OTHER
        CelebrateDialog(
            color = Color(g.argb),
            eyebrow = stringResource(R.string.dream),
            title = stringResource(R.string.dream_title, pet.name),
            text = dreamText(g, pet.name),
            onDismiss = {
                dreaming = false
                container.scope.launch { container.settings.update { it.copy(dreamDay = data.stats.today.toString(), dreams = it.dreams + g.name) } }
            },
        ) { DreamArt(g, Modifier.fillMaxSize()) }
    }
}

@Composable
fun dreamText(g: Genre, name: String): String = stringResource(
    when (g) {
        Genre.FANTASY -> R.string.dream_fantasy
        Genre.SCIFI -> R.string.dream_scifi
        Genre.MYSTERY -> R.string.dream_mystery
        Genre.HORROR -> R.string.dream_horror
        Genre.ROMANCE -> R.string.dream_romance
        Genre.ADVENTURE -> R.string.dream_adventure
        Genre.CLASSIC -> R.string.dream_classic
        Genre.HISTORY -> R.string.dream_history
        Genre.NONFICTION -> R.string.dream_nonfiction
        Genre.POETRY -> R.string.dream_poetry
        Genre.OTHER -> R.string.dream_other
    }, name,
)

/** A friend's familiar visiting for a day, with the book it recommends. */
@Composable
private fun GuestCard(data: FamiliarData, g: app.familiar.domain.Visit) {
    val container = LocalContext.current.container
    Spacer(Modifier.height(12.dp))
    UCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            data.guestLook?.let { FamiliarArt(it, Modifier.size(84.dp), fps = 4f) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.guest_title, g.name), style = UType.Strong)
                Text(
                    stringResource(R.string.guest_from, g.reader.ifBlank { stringResource(R.string.guest_reader) }) + " · " + stringResource(R.string.guest_hours, ((data.settings.guestUntil - data.now) / 3_600_000 + 1).toInt()),
                    style = UType.Small,
                )
            }
        }
        if (g.title.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.guest_recommends, g.title) + if (g.author.isNotBlank()) " · ${g.author}" else "", style = UType.Body)
            val have = data.books.any { it.title.equals(g.title, ignoreCase = true) }
            Spacer(Modifier.height(8.dp))
            if (have) Text(stringResource(R.string.guest_added), style = UType.Small.copy(color = U.c.leaf))
            else SoftButton(stringResource(R.string.guest_add), {
                container.write { dao().insertBook(Book(title = g.title, author = g.author, pages = 0, genre = g.genre.name, shelf = Shelf.WANT.name, added = System.currentTimeMillis())) }
            }, Modifier.fillMaxWidth(), icon = Icons.Rounded.Add)
        }
        TextButton(onClick = { container.scope.launch { container.settings.update { it.copy(guest = "", guestUntil = 0) } } }) {
            Text(stringResource(R.string.guest_bye), color = U.c.muted, style = UType.Button)
        }
    }
}

/** A short message on a tinted strip, with a cross to put it away when [onClose] is given. */
@Composable
private fun Notice(title: String, text: String, color: Color, onClose: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().clip(U.RMd).background(color.copy(alpha = 0.14f)).padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = if (onClose != null) 0.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = UType.Small.copy(color = color))
            Text(text, style = UType.Small.copy(color = U.c.ink))
        }
        if (onClose != null) IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, stringResource(R.string.nice), tint = U.c.muted, modifier = Modifier.size(18.dp)) }
    }
}

@Composable
private fun Tag(text: String) {
    Text(text, style = UType.Small.copy(color = U.c.ink), modifier = Modifier.clip(U.RSm).background(U.c.surface.copy(alpha = 0.85f)).padding(horizontal = 10.dp, vertical = 5.dp))
}

/** What the familiar is doing, in a line. */
@Composable
private fun speech(data: FamiliarData, sp: Species, name: String, seed: Int): String {
    val l = locale()
    val s = data.stats
    val state = when {
        s.stage == Stage.EGG -> Lines.State.EGG
        s.stone > 0.3f && sp == Species.PHOENIX -> Lines.State.ASH
        s.stone > 0.3f -> Lines.State.STONE
        s.fed >= 1f -> Lines.State.FED
        else -> Lines.State.HUNGRY
    }
    if (state == Lines.State.FED || state == Lines.State.HUNGRY) {
        // Now and then it reacts to the last book, the season or its own character.
        when (Math.floorMod(seed, 4)) {
            0 -> Lines.mood(l, s.mood, name)?.let { return it }
            2 -> data.companion?.let { return Lines.duo(l, name, it.name, seed / 4) }
            1 -> data.trait?.let { return Lines.trait(l, it, name, seed / 4) }
            3 -> Lines.season(l, data.season, name)?.let { return it }
        }
    }
    return Lines.line(l, sp, state, name, seed, tails(s))
}

/** The kitsune's tails: one for every genre read. */
private fun tails(s: app.familiar.domain.Stats) = app.familiar.domain.Genre.tails.count { it in s.genresFinished }

/** Growth and today's feeding, side by side in one small card. */
@Composable
private fun Vitals(data: FamiliarData, go: Go) {
    val pet = data.pet ?: return
    val s = data.stats
    val next = s.stage.next
    UCard(padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
        Row {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = U.c.mana, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.mana_title), style = UType.Small.copy(color = U.c.ink, fontWeight = FontWeight.SemiBold), maxLines = 1, modifier = Modifier.weight(1f))
                    Text(stringResource(R.string.mana_of, pet.mana, next?.from ?: app.familiar.domain.Ages.next(pet.mana)), style = UType.Small)
                }
                Spacer(Modifier.height(6.dp))
                Bar(Stage.progress(pet.mana), color = U.c.mana, track = U.c.manaSoft)
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.LocalFireDepartment, null, tint = U.c.ember, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.fed_title), style = UType.Small.copy(color = U.c.ink, fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Text(stringResource(R.string.fed_of, s.todayPages, data.settings.dailyGoal), style = UType.Small)
                }
                Spacer(Modifier.height(6.dp))
                Bar(s.fed, color = U.c.ember, track = U.c.emberSoft)
            }
        }
        Spacer(Modifier.height(10.dp))
        // The nearest little goal ("only 6 more pages and…"), or else how far the next stage is.
        val sparks = Den.sparks(data.pets, data.settings.spent)
        val cheapest = Room.shop.filter { it.name !in data.settings.owned }.minOfOrNull { it.price }
        val nudge = Nudge.next(s, sparks, cheapest, data.reading.firstOrNull())
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (nudge != null) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = U.c.mana, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                when {
                    nudge != null -> nudgeText(nudge, pet.name)
                    // Past ancient: on to the next age (#132).
                    next == null -> stringResource(R.string.mana_to_age, app.familiar.domain.Ages.roman(app.familiar.domain.Ages.of(pet.mana) + 1), app.familiar.domain.Ages.next(pet.mana) - pet.mana)
                    s.stage == Stage.EGG -> stringResource(R.string.mana_to_hatch, next.from - pet.mana)
                    else -> stringResource(R.string.mana_to_next, stageName(next), next.from - pet.mana)
                },
                style = UType.Small.copy(color = if (nudge != null) U.c.ink else U.c.muted), modifier = Modifier.weight(1f),
            )
            // Guardian candles waiting to keep the streak.
            if (data.settings.candles > 0) Text(
                stringResource(R.string.guard_n, data.settings.candles), style = UType.Small.copy(color = U.c.gold),
                modifier = Modifier.clip(U.RSm).clickable { go.furnish() }.padding(4.dp),
            )
        }
    }
}

/** The rest of the den, a tap away each: six doors of one size, three to a row, each with what waits behind it. */
@Composable
private fun Rooms(data: FamiliarData, go: Go) {
    val s = data.stats
    val sparks = Den.sparks(data.pets, data.settings.spent)
    val eggs = s.unlocked.count { u -> data.pets.none { it.species == u.name } }
    // The dot is for news only: eggs not yet looked at in the bestiary.
    val newEggs = s.unlocked.any { u -> u.name !in data.settings.seenEggs && data.pets.none { it.species == u.name } }
    val feats = app.familiar.domain.Feats.all
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RoomTile(Icons.Rounded.Chair, stringResource(R.string.den_furnish), "\u2726 $sparks", U.c.gold, U.c.goldSoft, Modifier.weight(1f)) { go.furnish() }
            RoomTile(
                Icons.Rounded.Pets, stringResource(R.string.bestiary),
                if (eggs > 0) stringResource(R.string.eggs_short, eggs) else "${data.pets.size}/${Species.entries.size}",
                U.c.leaf, U.c.leafSoft, Modifier.weight(1f), badge = newEggs,
            ) { go.bestiary() }
            RoomTile(Icons.Rounded.EmojiEvents, stringResource(R.string.feats), "${feats.count { it.id in data.earned }}/${feats.size}", U.c.ember, U.c.emberSoft, Modifier.weight(1f)) { go.feats() }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RoomTile(Icons.Rounded.Inventory2, stringResource(R.string.casket), "${data.owned.size}/${Trinket.entries.size}", U.c.accent, U.c.accentSoft, Modifier.weight(1f)) { go.casket() }
            RoomTile(Icons.Rounded.FormatQuote, stringResource(R.string.quotes), data.quotes.size.toString(), U.c.accent, U.c.accentSoft, Modifier.weight(1f)) { go.quotes() }
            RoomTile(
                Icons.Rounded.QrCode2, stringResource(R.string.visit),
                if (data.guest != null) stringResource(R.string.den_guest_here) else stringResource(R.string.den_visit_sub),
                U.c.mana, U.c.manaSoft, Modifier.weight(1f),
            ) { go.visit() }
        }
    }
}

/**
 * The medal nearest to earning: its picture, how far along it is, and what it is for. Only measures with some
 * way to go and a start made, so it is always something within reach.
 */
@Composable
private fun NextFeat(data: FamiliarData, go: Go) {
    val l = locale()
    val next = remember(data.feats, data.earned) {
        app.familiar.domain.Feats.all
            .filter { it.id !in data.earned && !it.feat.hidden && it.target > 1 }
            .map { it to ((data.feats[it.feat] ?: 0) / it.target.toFloat()) }
            .filter { it.second > 0f }
            .maxByOrNull { it.second }
    } ?: return
    val (a, share) = next
    val have = data.feats[a.feat] ?: 0
    Spacer(Modifier.height(8.dp))
    UCard(onClick = { go.feats(a.id) }, padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            app.familiar.ui.components.BadgeArt(a, false, Modifier.size(44.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.feat_next).uppercase(), style = UType.Eyebrow)
                Text(app.familiar.content.FeatNames.name(l, a), style = UType.Strong, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(app.familiar.content.FeatNames.what(l, a), style = UType.Small.copy(color = U.c.muted), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Bar(share, Modifier.weight(1f), color = U.c.gold, track = U.c.goldSoft)
                    Spacer(Modifier.width(8.dp))
                    Text(String.format(l, "%,d / %,d", have, a.target), style = UType.Small)
                }
            }
        }
    }
}

@Composable
private fun RoomTile(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, value: String?, color: Color, soft: Color, modifier: Modifier, badge: Boolean = false, onClick: () -> Unit) {
    Column(
        modifier.clip(U.RMd).background(soft).clickable(onClickLabel = label, onClick = onClick).padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box {
            Icon(icon, null, tint = color, modifier = Modifier.size(24.dp))
            // Something waits behind this door (an egg to take).
            if (badge) Box(Modifier.align(Alignment.TopEnd).padding(start = 18.dp).size(9.dp).clip(androidx.compose.foundation.shape.CircleShape).background(U.c.danger))
        }
        Spacer(Modifier.height(4.dp))
        Text(label, style = UType.Small.copy(color = U.c.ink, fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value ?: " ", style = UType.Small.copy(color = color), maxLines = 1)
    }
}
