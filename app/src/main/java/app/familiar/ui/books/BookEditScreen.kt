package app.familiar.ui.books

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import app.familiar.ui.components.BookCover
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.familiar.R
import app.familiar.container
import app.familiar.data.Book
import app.familiar.data.Shelf
import app.familiar.domain.Genre
import app.familiar.ui.FamiliarData
import app.familiar.ui.Go
import app.familiar.ui.components.Chip
import app.familiar.ui.components.HoursMinutesField
import app.familiar.ui.components.PrimaryButton
import app.familiar.ui.components.SectionTitle
import app.familiar.ui.components.TopBar
import app.familiar.ui.components.UTextField
import app.familiar.ui.shelfName
import app.familiar.ui.theme.U
import app.familiar.ui.theme.UType

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BookEditScreen(id: Long, data: FamiliarData, go: Go, newSeries: String = "", on: String = "") {
    val container = LocalContext.current.container
    val old = data.book(id)
    var title by remember { mutableStateOf(old?.title ?: "") }
    var author by remember { mutableStateOf(old?.author ?: "") }
    var pages by remember { mutableStateOf(old?.pages?.takeIf { it > 0 }?.toString() ?: "") }
    var page by remember { mutableStateOf(old?.page?.takeIf { it > 0 }?.toString() ?: "") }
    var genre by remember { mutableStateOf(old?.let { Genre.of(it.genre) } ?: Genre.FANTASY) }
    var sub by remember { mutableStateOf(old?.sub ?: "") }
    // a new book added from a shelf goes on that shelf (#118): Want to read, Read, or one of the reader's own
    var shelf by remember { mutableStateOf(old?.shelfOf ?: listOf(Shelf.WANT, Shelf.DONE).firstOrNull { it.name == on } ?: Shelf.READING) }
    var cover by remember { mutableStateOf(old?.cover ?: "") }
    var audio by remember { mutableStateOf(old?.audio ?: false) }
    var ebook by remember { mutableStateOf(old?.ebook ?: false) }
    var quick by remember { mutableStateOf(old?.quick ?: false) }
    var foreign by remember { mutableStateOf(old?.foreign ?: false) }
    var about by remember { mutableStateOf(old?.about ?: "") }
    val context = androidx.compose.ui.platform.LocalContext.current
    var series by remember { mutableStateOf(old?.series ?: newSeries) }
    // The whole cycle at once (#37): how many volumes it has; the missing ones go to «Want to read».
    var cycleOf by remember { mutableStateOf("") }
    // A new volume of a cycle gets the next number.
    var tags by remember { mutableStateOf(old?.tagList?.toSet() ?: setOfNotNull(on.removePrefix("own:").takeIf { on.startsWith("own:") && it.isNotBlank() })) }
    var volume by remember {
        mutableStateOf(old?.volume?.toString() ?: if (newSeries.isBlank()) "" else ((data.books.filter { it.series.equals(newSeries, true) }.mapNotNull { it.volume }.maxOrNull() ?: 0) + 1).toString())
    }
    // For a book added as already read: the day it was finished and its stars (0 for none yet).
    var finished by remember { mutableStateOf(System.currentTimeMillis()) }
    var rating by remember { mutableIntStateOf(0) }
    var pickingDate by remember { mutableStateOf(false) }
    var begun by remember { mutableStateOf<Long?>(null) }
    var pickingStart by remember { mutableStateOf(false) }
    var allCycles by remember { mutableStateOf(false) }
    // The length is optional: 0 means not known yet.
    val total = pages.toIntOrNull()?.takeIf { it in 1..20000 } ?: 0
    val beyondEnd = total > 0 && (page.toIntOrNull() ?: 0) > total
    // How far through, for readers and players that only show a percent: it sets the page.
    var percent by remember { mutableStateOf("") }
    val invalidPercent = (percent.toIntOrNull() ?: 0) > 100
    val ok = !invalidPercent && !beyondEnd && title.isNotBlank() && (pages.isBlank() || total > 0)
    @Composable
    fun PercentField(modifier: Modifier) = UTextField(percent, {
        percent = it.filter(Char::isDigit).take(3)
        percent.toIntOrNull()?.takeIf { it <= 100 }?.let { p -> page = Book.atPercent(total, p).toString() }
    }, modifier, number = true, placeholder = Book.percentOf(total, page.toIntOrNull() ?: 0).toString(), suffix = "%")
    @Composable
    fun CatalogSearch() {
        SectionTitle(stringResource(R.string.search_title))
        BookSearch { f ->
            title = f.title
            author = f.author
            f.pages?.let { pages = it.toString(); percent = "" }
            cover = f.cover
            if (about.isBlank()) about = f.about
        }
    }
    Column(Modifier.fillMaxSize().background(U.screen).statusBarsPadding().imePadding()) {
        TopBar(stringResource(if (old == null) R.string.book_add else R.string.book_edit), { go.back() })
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
            if (old == null) CatalogSearch()
            SectionTitle(stringResource(R.string.f_title))
            UTextField(title, { title = it.take(120) }, placeholder = stringResource(R.string.f_title_hint))
            SectionTitle(stringResource(R.string.f_author))
            UTextField(author, { author = it.take(80) }, placeholder = stringResource(R.string.f_author_hint))
            if (old != null) BookSection(R.string.book_catalog) { CatalogSearch() }
            // The same book on the shelves already (#111): the same title, and the same author when both are given.
            val twin = remember(title, author, data.books) {
                fun norm(t: String) = t.lowercase().replace('ё', 'е').filter { it.isLetterOrDigit() }
                val t = norm(title); val a = norm(author)
                if (old != null || t.length < 2) null
                else data.books.firstOrNull { b -> norm(b.title) == t && (a.isEmpty() || norm(b.author).isEmpty() || norm(b.author) == a) }
            }
            twin?.let { b ->
                Text(stringResource(R.string.f_twin, shelfName(b.shelfOf)), style = UType.Small.copy(color = U.c.gold),
                    modifier = Modifier.padding(top = 6.dp).clickable { go.book(b.id) })
            }
            // On paper, an e-book, or an audiobook counted in minutes.
            SectionTitle(stringResource(R.string.f_format))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip(stringResource(R.string.f_paper), !audio && !ebook, { audio = false; ebook = false })
                Chip(stringResource(R.string.f_ebook), !audio && ebook, { audio = false; ebook = true })
                Chip(stringResource(R.string.f_audio), audio, { audio = true; ebook = false })
            }
            if (audio) Text(stringResource(R.string.f_audio_sub), style = UType.Small.copy(color = U.c.muted), modifier = Modifier.padding(top = 6.dp))
            if (audio) {
                // An audiobook's length as the shop or the player shows it: hours and minutes.
                SectionTitle(stringResource(R.string.f_minutes))
                HoursMinutesField(pages.toIntOrNull(), { pages = it?.toString() ?: ""; percent = "" })
                SectionTitle(stringResource(R.string.f_minute_now))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HoursMinutesField(page.toIntOrNull(), { page = it?.toString() ?: ""; percent = "" }, Modifier.weight(2f))
                    if (total > 0) PercentField(Modifier.weight(1f))
                }
            } else Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
                    SectionTitle(stringResource(R.string.f_pages))
                    UTextField(pages, { pages = it.filter(Char::isDigit).take(5); percent = "" }, number = true, placeholder = stringResource(R.string.f_pages_optional))
                }
                Column(Modifier.weight(1f)) {
                    SectionTitle(stringResource(R.string.f_page_now))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        UTextField(page, { page = it.filter(Char::isDigit).take(5); percent = "" }, Modifier.weight(1f), number = true, placeholder = "0")
                        if (total > 0) PercentField(Modifier.weight(1f))
                    }
                }
            }
            if (total == 0) Text(stringResource(R.string.f_percent_note), style = UType.Small.copy(color = U.c.muted), modifier = Modifier.padding(top = 6.dp))
            if (pages.isNotEmpty() && total == 0) Text(stringResource(R.string.bad_total), style = UType.Muted.copy(color = U.c.danger))
            if (invalidPercent) Text(stringResource(R.string.percent_range), style = UType.Muted.copy(color = U.c.danger))
            if (beyondEnd) Text(
                if (audio) stringResource(R.string.time_range, app.familiar.ui.hm(0), app.familiar.ui.hm(total))
                else stringResource(R.string.page_limits, 0, total), style = UType.Muted.copy(color = U.c.danger),
            )
            if (old == null) {
                SectionTitle(stringResource(R.string.f_shelf))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(Shelf.READING, Shelf.WANT, Shelf.DONE).forEach { s -> Chip(shelfName(s), shelf == s, { shelf = s }) }
                }
                // A book read before Familiar: when it was finished and how it was. It feeds nobody, but counts on the tree.
                if (shelf == Shelf.DONE) {
                    Text(stringResource(R.string.f_read_before), style = UType.Small.copy(color = U.c.muted), modifier = Modifier.padding(top = 6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.finished_on, app.familiar.ui.dateShort(finished)), style = UType.Strong, modifier = Modifier.weight(1f))
                        TextButton(onClick = { pickingDate = true }) { Text(stringResource(R.string.edit), color = U.c.accent, style = UType.Button) }
                    }
                    // And when it was begun, for the calendar (#30).
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(begun?.let { stringResource(R.string.started_on, app.familiar.ui.dateShort(it)) } ?: stringResource(R.string.started_unknown), style = UType.Sub, modifier = Modifier.weight(1f))
                        TextButton(onClick = { pickingStart = true }) { Text(stringResource(R.string.edit), color = U.c.accent, style = UType.Button) }
                    }
                    Text(stringResource(R.string.your_rating), style = UType.Muted)
                    app.familiar.ui.components.StarPicker(rating) { rating = it }
                }
            }
            BookSection(R.string.book_details) {
                SectionTitle(stringResource(R.string.f_cover))
                CoverPicker(title, genre, cover, app.familiar.domain.OwnGenre.key(sub, genre).let { k -> data.genres.firstOrNull { it.key == k }?.argb }) { cover = it }
                // What it's about (#100): the catalogue's words, or the reader's own.
                SectionTitle(stringResource(R.string.f_about))
                UTextField(about, { about = it.take(app.familiar.data.Covers.ABOUT_MAX) }, placeholder = stringResource(R.string.f_about_hint), minLines = 3)
            }
            BookSection(R.string.book_series_more, newSeries.isNotBlank()) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(2f)) {
                        SectionTitle(stringResource(R.string.f_series))
                        UTextField(series, { series = it.take(80) }, placeholder = stringResource(R.string.f_series_hint))
                    }
                    Column(Modifier.weight(1f)) {
                        SectionTitle(stringResource(R.string.f_volume))
                        UTextField(volume, { volume = it.filter(Char::isDigit).take(3) }, number = true, placeholder = "1")
                    }
                }
                if (old == null && series.isNotBlank()) {
                    SectionTitle(stringResource(R.string.f_cycle_total))
                    UTextField(cycleOf, { cycleOf = it.filter(Char::isDigit).take(2) }, number = true, placeholder = stringResource(R.string.f_cycle_total_hint))
                    if ((cycleOf.toIntOrNull() ?: 0) > 1) Text(stringResource(R.string.f_cycle_total_note), style = UType.Small.copy(color = U.c.muted), modifier = Modifier.padding(top = 6.dp))
                }
                // The cycles on the shelves, the latest first: the ones that match what's typed, or all of them on request.
                val known = remember(data.books) { app.familiar.domain.Series.all(data.books).map { it.name } }
                val typed = series.trim()
                val fits = if (typed.isEmpty()) known else known.filter { it.contains(typed, true) && !it.equals(typed, true) }
                if (fits.isNotEmpty()) FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    (if (allCycles) fits else fits.take(CYCLES_SHOWN)).forEach { n -> Chip(n.take(28), false, { series = n; allCycles = false }) }
                    if (!allCycles && fits.size > CYCLES_SHOWN) Chip(stringResource(R.string.f_series_all, fits.size), false, { allCycles = true }, U.c.gold)
                }
            }
            BookSection(R.string.book_group) {
                SectionTitle(stringResource(R.string.f_genre))
                GenrePicker(genre, sub, data.genres, data.books) { g, s -> genre = g; sub = s }
                Text(stringResource(R.string.f_genre_note), style = UType.Small.copy(color = U.c.muted), modifier = Modifier.padding(top = 6.dp))
                SectionTitle(stringResource(R.string.f_shelves))
                ShelfChips(data.shelves, tags) { tags = it }
            }
            BookSection(R.string.reading_options) {
                // A comic or a book of poems goes by fast; the familiar shouldn't doubt it (#83).
                if (!audio) {
                    Spacer(Modifier.height(4.dp))
                    Chip(stringResource(R.string.f_quick), quick, { quick = !quick })
                    if (quick) Text(stringResource(R.string.f_quick_note), style = UType.Small.copy(color = U.c.muted))
                }
                // A book in a language being learned: the myna's favourite (#39).
                Spacer(Modifier.height(4.dp))
                Chip(stringResource(R.string.f_foreign), foreign, { foreign = !foreign })
            }
            Spacer(Modifier.height(20.dp))
        }
        PrimaryButton(
            stringResource(R.string.save),
            {
                val now = System.currentTimeMillis()
                val read = old == null && shelf == Shelf.DONE
                val p = if (read) total else (page.toIntOrNull() ?: 0).coerceIn(0, if (total > 0) total else 99_999)
                val b = (old ?: Book(title = "", pages = total, genre = genre.name, added = if (read) finished else now)).copy(
                    title = title.trim(), author = author.trim(), pages = total, genre = genre.name, sub = sub.trim(), page = p, cover = cover, audio = audio, ebook = ebook && !audio, quick = quick && !audio, foreign = foreign, about = about.trim(), tags = tags.joinToString("\n"), series = series.trim(), volume = volume.toIntOrNull()?.takeIf { series.isNotBlank() },
                    shelf = if (old == null) shelf.name else old.shelf,
                    started = old?.started ?: if (shelf == Shelf.READING) now else if (read) begun?.coerceAtMost(finished) else null,
                    finished = if (read) finished else old?.finished,
                    rating = if (read) rating.takeIf { it in 1..10 } else old?.rating,
                )
                // The other volumes of the cycle, as many as it has, wait on «Want to read»; those on the shelves already are skipped.
                val total = (cycleOf.toIntOrNull() ?: 0).coerceAtMost(50)
                val name = series.trim()
                val have = data.books.filter { it.series.equals(name, true) }.mapNotNull { it.volume }.toSet() + listOfNotNull(b.volume)
                val rest = if (old == null && name.isNotBlank() && total > 1) (1..total).filter { it !in have } else emptyList()
                val volumeTitle = context.getString(R.string.cycle_volume_title)
                container.write {
                    if (old == null) dao().insertBook(b) else dao().updateBook(b)
                    rest.forEach { k ->
                        dao().insertBook(Book(title = volumeTitle.format(name, k), author = b.author, pages = 0, genre = b.genre, sub = b.sub, shelf = Shelf.WANT.name, added = now + k, series = name, volume = k, audio = b.audio, ebook = b.ebook, quick = b.quick))
                    }
                }
                go.back()
            },
            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp).navigationBarsPadding(),
            enabled = ok,
        )
    }
    if (pickingStart) app.familiar.ui.components.DateTimeDialog(begun ?: finished, { pickingStart = false }, time = false) { begun = it; pickingStart = false }
    if (pickingDate) app.familiar.ui.components.DateTimeDialog(finished, { pickingDate = false }, time = false) { finished = it; pickingDate = false }
}

/** How many of the cycles show as chips before "All cycles". */
private const val CYCLES_SHOWN = 6


@Composable
private fun BookSection(label: Int, initiallyOpen: Boolean = false, content: @Composable () -> Unit) {
    var open by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(initiallyOpen) }
    Row(
        Modifier.fillMaxWidth().padding(top = 10.dp).background(U.c.surface2, U.RSm)
            .clickable { open = !open }.padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(label), style = UType.Button.copy(color = U.c.ink), modifier = Modifier.weight(1f))
        Text(if (open) "−" else "+", style = UType.Strong.copy(color = U.c.accent))
    }
    if (open) content()
}
