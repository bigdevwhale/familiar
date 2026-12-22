package app.familiar.ui.books

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.background
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ViewWeek
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.material3.AlertDialog
import app.familiar.ui.components.UTextField
import app.familiar.R
import app.familiar.container
import app.familiar.data.Shelf
import androidx.compose.material.icons.rounded.Share
import app.familiar.ui.FamiliarData
import app.familiar.ui.Go
import app.familiar.ui.components.Bar
import app.familiar.ui.components.BookCover
import app.familiar.ui.components.Chip
import app.familiar.ui.components.ConfirmDialog
import app.familiar.ui.components.PrimaryButton
import app.familiar.ui.components.SectionTitle
import app.familiar.ui.components.SoftButton
import app.familiar.ui.components.TopBar
import app.familiar.ui.components.UCard
import app.familiar.ui.dateShort
import app.familiar.ui.mana
import app.familiar.ui.pages
import app.familiar.ui.bookColor
import app.familiar.ui.bookGenre
import app.familiar.ui.shelfName
import app.familiar.ui.theme.U
import app.familiar.ui.theme.UType

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BookScreen(id: Long, data: FamiliarData, go: Go) {
    val container = LocalContext.current.container
    val book = data.book(id)
    var deleting by remember { mutableStateOf(false) }
    var looking by remember { mutableStateOf(false) }
    var abandoning by remember { mutableStateOf(false) }
    // The day it was finished (or put down) can be moved: an imported book arrives dated the day of the import.
    var redating by remember { mutableStateOf(false) }
    var addingNote by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<app.familiar.data.Quote?>(null) }
    var restarting by remember { mutableStateOf(false) }
    var quoting by remember { mutableStateOf(false) }
    var rereading by remember { mutableStateOf(false) }
    var unfinishing by remember { mutableStateOf(false) }
    if (book == null) {
        LaunchedEffect(Unit) { go.back() }
        return
    }
    val sittings = data.readings.filter { it.bookId == id }.sortedByDescending { it.end }
    // A sitting written on the wrong day, moved to another (#116).
    var moving by remember { mutableStateOf<app.familiar.data.Reading?>(null) }
    // The keyboard takes its part of the screen, so the note at the very bottom can still be scrolled up into view.
    Column(Modifier.fillMaxSize().background(U.screen).statusBarsPadding().imePadding()) {
        TopBar("", { go.back() }) {
            if (book.shelfOf != Shelf.WANT && book.shelfOf != Shelf.ABANDONED) IconButton(onClick = { go.share(app.familiar.ui.share.Cards.Kind.BOOK, id) }) {
                Icon(Icons.Rounded.Share, stringResource(R.string.share), tint = U.c.muted)
            }
            IconButton(onClick = { go.editBook(id) }) { Icon(Icons.Rounded.Edit, stringResource(R.string.edit), tint = U.c.muted) }
            IconButton(onClick = { deleting = true }) { Icon(Icons.Rounded.Delete, stringResource(R.string.delete), tint = U.c.muted) }
        }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).navigationBarsPadding().padding(bottom = 24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BookCover(book, Modifier.width(104.dp).height(150.dp))
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(book.title, style = UType.Title)
                    if (book.author.isNotBlank()) Text(book.author, style = UType.Sub)
                    Spacer(Modifier.height(6.dp))
                    Text("${bookGenre(book)} · ${shelfName(book.shelfOf)}", style = UType.Small.copy(color = bookColor(book)))
                    if (book.series.isNotBlank()) Text(
                        (book.volume?.let { stringResource(R.string.volume_n, it) + " · " } ?: "") + book.series + "  ›",
                        style = UType.Small.copy(color = U.c.gold),
                        modifier = Modifier.fillMaxWidth().clickable { go.series(book.series) }.padding(vertical = 9.dp),
                    )
                    Spacer(Modifier.height(10.dp))
                    if (book.pages > 0) Bar(book.fraction, color = U.c.accent, track = U.c.accentSoft)
                    Spacer(Modifier.height(4.dp))
                    Text(app.familiar.ui.progressLabel(book), style = UType.Small)
                    app.familiar.domain.Insights.forecast(book, data.stats)?.let {
                        Text(stringResource(R.string.forecast, app.familiar.ui.dateOf(it)), style = UType.Small.copy(color = U.c.muted), modifier = Modifier.padding(top = 2.dp))
                    }
                    // When it was begun (it paints the calendar, #30): one tappable line in the header.
                    if (book.shelfOf == Shelf.READING || book.shelfOf == Shelf.PAUSED || book.shelfOf == Shelf.DONE) Text(
                        (book.started?.let { stringResource(R.string.started_on, dateShort(it)) } ?: stringResource(R.string.started_unknown)) + "  ✎",
                        style = UType.Small.copy(color = U.c.accent), modifier = Modifier.padding(top = 4.dp).clickable { restarting = true },
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            when (book.shelfOf) {
                Shelf.READING, Shelf.PAUSED -> {
                    PrimaryButton(stringResource(R.string.ritual_start), { go.ritual(id) }, Modifier.fillMaxWidth(), icon = Icons.Rounded.LocalFireDepartment)
                    Spacer(Modifier.height(8.dp))
                    var status by remember { mutableStateOf(false) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ActionTile(Icons.Rounded.Edit, stringResource(R.string.log_pages), Modifier.weight(1f)) { go.log(id) }
                        androidx.compose.foundation.layout.Box(Modifier.weight(1f)) {
                            ActionTile(Icons.Rounded.MoreVert, stringResource(R.string.book_status), Modifier.fillMaxWidth()) { status = true }
                            androidx.compose.material3.DropdownMenu(status, { status = false }, containerColor = U.c.bg) {
                                androidx.compose.material3.DropdownMenuItem(
                                    text = { Text(stringResource(if (book.shelfOf == Shelf.PAUSED) R.string.resume else R.string.pause), style = UType.Body) },
                                    onClick = {
                                        status = false
                                        val target = if (book.shelfOf == Shelf.PAUSED) Shelf.READING else Shelf.PAUSED
                                        container.write { dao().updateBook(book.copy(shelf = target.name)) }
                                    },
                                )
                                androidx.compose.material3.DropdownMenuItem(
                                    text = { Text(stringResource(R.string.abandon_short), style = UType.Body.copy(color = U.c.danger)) },
                                    onClick = { status = false; abandoning = true },
                                )
                            }
                        }
                    }
                }
                Shelf.WANT -> PrimaryButton(stringResource(R.string.start_reading), {
                    container.write { dao().updateBook(book.copy(shelf = Shelf.READING.name, started = System.currentTimeMillis())) }
                }, Modifier.fillMaxWidth())
                // Put down for good: the day and the reader's reason, and a way back.
                Shelf.ABANDONED -> {
                    UCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(book.finished?.let { stringResource(R.string.abandoned_on, dateShort(it)) } ?: stringResource(R.string.shelf_abandoned), style = UType.Strong, modifier = Modifier.weight(1f))
                            TextButton(onClick = { redating = true }) { Text(stringResource(R.string.edit), color = U.c.accent, style = UType.Button) }
                        }
                        if (book.note.isNotBlank()) Text("«" + book.note + "»", style = UType.Sub.copy(fontStyle = FontStyle.Italic), modifier = Modifier.padding(top = 6.dp))
                    }
                    Spacer(Modifier.height(8.dp))
                    SoftButton(stringResource(R.string.abandon_undo), {
                        container.write { dao().updateBook(book.copy(shelf = Shelf.READING.name, finished = null)) }
                    }, Modifier.fillMaxWidth(), icon = Icons.Rounded.LocalFireDepartment)
                }
                Shelf.DONE -> {
                    UCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.finished_on, dateShort(book.finished ?: book.added)), style = UType.Strong, modifier = Modifier.weight(1f))
                            TextButton(onClick = { redating = true }) { Text(stringResource(R.string.edit), color = U.c.accent, style = UType.Button) }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(stringResource(R.string.your_rating), style = UType.Muted)
                        app.familiar.ui.components.StarPicker(book.rating ?: 0) { r -> container.write { dao().updateBook(book.copy(rating = r.takeIf { it > 0 })) } }
                        if (book.reread > 0) Text(stringResource(R.string.reread_n, book.reread + 1), style = UType.Small.copy(color = U.c.gold))
                    }
                    Spacer(Modifier.height(8.dp))
                    // Back to the first page, for the pleasure of it: the storyteller cat loves that.
                    SoftButton(stringResource(R.string.reread), { rereading = true }, Modifier.fillMaxWidth(), icon = Icons.Rounded.Replay)
                    // Marked finished by mistake: back to reading, at the page it really is.
                    TextButton(onClick = { unfinishing = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.unfinish), color = U.c.muted, style = UType.Button)
                    }
                }
            }

            // What it's about (#100): a few lines, the rest on a tap.
            if (book.about.isNotBlank()) {
                var whole by rememberSaveable(id) { mutableStateOf(false) }
                SectionTitle(stringResource(R.string.f_about))
                Text(
                    book.about, style = UType.Body, maxLines = if (whole) Int.MAX_VALUE else ABOUT_LINES,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { whole = !whole }.animateContentSize(),
                )
            }

            // Below the actions, one thing at a time instead of a long scroll: what you wrote, the sittings, its place.
            var tab by rememberSaveable { mutableStateOf(0) }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(U.c.surface2).padding(4.dp)) {
                listOf(R.string.book_tab_notes, R.string.book_tab_sittings, R.string.book_tab_people, R.string.book_tab_place).forEachIndexed { n, res ->
                    val on = tab == n
                    Text(
                        stringResource(res), style = UType.Button.copy(color = if (on) U.c.ink else U.c.muted, textAlign = androidx.compose.ui.text.style.TextAlign.Center, fontSize = 13.5.sp), maxLines = 1,
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(if (on) U.c.bg else Color.Transparent).clickable { tab = n }.padding(vertical = 10.dp),
                    )
                }
            }
            when (tab) {
                0 -> {
            // Thoughts of the reader's own, made along the way (#67), and pictures of its heroes (#100): those can come before the first page.
            run {
                val notes = data.notes.filter { it.bookId == id }.sortedBy { it.at }
                SectionTitle(stringResource(R.string.notes))
                notes.forEach { n ->
                    UCard(Modifier.padding(bottom = 8.dp), onClick = { editingNote = n }) {
                        if (n.picture.isNotBlank()) NotePicture(n.picture, Modifier.fillMaxWidth().padding(bottom = if (n.text.isNotBlank()) 8.dp else 0.dp))
                        if (n.text.isNotBlank()) Text(n.text, style = UType.Body)
                        quotePlace(n, book).takeIf { it.isNotBlank() }.let { place ->
                            Text(listOfNotNull(place, dateShort(n.at)).joinToString(" · "), style = UType.Small.copy(color = U.c.muted), modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                }
                SoftButton(stringResource(R.string.note_add), { addingNote = true }, Modifier.fillMaxWidth(), color = U.c.accent, soft = U.c.accentSoft, icon = Icons.Rounded.EditNote)
            }

            // Lines copied out of it.
            if (book.shelfOf != Shelf.WANT) {
                val quotes = data.quotes.filter { it.bookId == id }
                SectionTitle(stringResource(R.string.quotes))
                if (quotes.isNotEmpty()) UCard(onClick = { go.quotes(id) }) {
                    quotes.take(2).forEachIndexed { i, q ->
                        if (i > 0) HorizontalDivider(Modifier.padding(vertical = 10.dp), color = U.c.line)
                        Text(stringResource(R.string.quote_marks, q.text), style = UType.Quote.copy(fontSize = 18.sp, lineHeight = 23.sp), maxLines = 4, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        quotePlace(q, book).takeIf { it.isNotBlank() }?.let { Text(it, style = UType.Small.copy(color = U.c.muted), modifier = Modifier.padding(top = 4.dp)) }
                    }
                    if (quotes.size > 2) Text(stringResource(R.string.quotes_all, quotes.size), style = UType.Small.copy(color = U.c.accent), modifier = Modifier.padding(top = 10.dp))
                }
                SoftButton(stringResource(R.string.quote_add), { quoting = true }, Modifier.fillMaxWidth().padding(top = if (quotes.isEmpty()) 0.dp else 8.dp), icon = Icons.Rounded.FormatQuote)
            }

            if (book.shelfOf == Shelf.WANT) Text(stringResource(R.string.book_notes_later), style = UType.Muted, modifier = Modifier.padding(top = 16.dp))

            // A note for later: what the book was like, why it was put down.
            if (book.shelfOf == Shelf.DONE || book.shelfOf == Shelf.ABANDONED) {
                SectionTitle(stringResource(R.string.note_title))
                NoteField(book.note) { n -> container.write { dao().updateBook(book.copy(note = n)) } }
            }
                }
                1 -> {
            SectionTitle(stringResource(R.string.chronicle))
            if (sittings.isEmpty()) Text(stringResource(R.string.no_sittings), style = UType.Muted)
            else UCard {
                sittings.forEachIndexed { i, r ->
                    if (i > 0) HorizontalDivider(Modifier.padding(vertical = 10.dp), color = U.c.line)
                    // Room inside the rounded corners: they cut the first digits of the date and the pages (#135).
                    Row(Modifier.clip(U.RSm).clickable { moving = r }.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(dateShort(r.end), style = UType.Strong.copy(fontSize = 14.sp))
                            Text(
                                (if (r.listened) "🎧 " else "") + when {
                                    book.audio -> app.familiar.ui.amount(r.pages, true) + " · " + app.familiar.ui.hm(r.fromPage) + "–" + app.familiar.ui.hm(r.toPage)
                                    // Listened or read by the candle without a page: only the time is known.
                                    r.pages == 0 && r.timed -> stringResource(R.string.minutes_n, r.minutes)
                                    else -> pages(r.pages) + (if (r.timed) " · " + stringResource(R.string.minutes_n, r.minutes) else "") + " · " + stringResource(R.string.page_range, r.fromPage, r.toPage)
                                },
                                style = UType.Small.copy(color = U.c.muted),
                            )
                        }
                        Text("+${mana(r.mana)}", style = UType.Small.copy(color = U.c.mana))
                    }
                    if (r.item.isNotBlank()) Text(stringResource(R.string.item_swallowed, r.item), style = UType.Small.copy(color = U.c.leaf), modifier = Modifier.padding(top = 4.dp))
                }
            }
            if (sittings.isNotEmpty()) Text(stringResource(R.string.sitting_move_hint), style = UType.Small, modifier = Modifier.padding(top = 6.dp))
            moving?.let { r -> MoveSitting(r, { moving = null }, onDelete = { container.write { app.familiar.data.Library.removeSitting(dao(), r) }; moving = null }) { day -> container.write { dao().updateReading(app.familiar.domain.Sittings.moved(r, day)) }; moving = null } }

                }
                // The people of the book and their bonds (#146).
                2 -> PeopleTab(book, data)
                else -> {
            SectionTitle(stringResource(R.string.f_shelves))
            ShelfChips(data.shelves, book.tagList.toSet()) { t -> container.write { dao().updateBook(book.copy(tags = t.joinToString(NL))) } }

            // How it stands on the shelf of spines, and what its spine looks like.
            SoftButton(stringResource(R.string.book_look), { looking = true }, Modifier.fillMaxWidth().padding(top = 12.dp), color = U.c.gold, soft = U.c.goldSoft, icon = Icons.Rounded.ViewWeek)
            if (looking) BookLookSheet(book, data.books) { looking = false }

            if (book.shelfOf != Shelf.DONE) {
                SectionTitle(stringResource(R.string.move_to))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Back from the abandoned shelf, the day it was put down goes.
                    listOf(Shelf.READING, Shelf.WANT, Shelf.PAUSED).filter { it != book.shelfOf }.forEach { sh ->
                        Chip(shelfName(sh), false, { container.write { dao().updateBook(book.copy(shelf = sh.name, finished = if (book.shelfOf == Shelf.ABANDONED) null else book.finished)) } })
                    }
                    if (book.shelfOf != Shelf.ABANDONED) Chip(shelfName(Shelf.ABANDONED), false, { abandoning = true })
                    Chip(stringResource(R.string.mark_done), false, { go.log(id) })
                }
            }
                }
            }
        }
    }
    if (addingNote) QuoteDialog(book, null, { addingNote = false }, page = if (book.audio) 0 else book.page, note = true) { text, page, picture ->
        container.write { dao().insertQuote(app.familiar.data.Quote(bookId = book.id, text = text, page = page, at = System.currentTimeMillis(), note = true, picture = picture)) }
    }
    editingNote?.let { n ->
        QuoteDialog(book, n, { editingNote = null }, onDelete = { container.write { dao().deleteQuote(n) } }) { text, page, picture ->
            container.write { dao().updateQuote(n.copy(text = text, page = page, picture = picture)) }
        }
    }
    if (redating) app.familiar.ui.components.DateTimeDialog(book.finished ?: book.added, { redating = false }, time = false) { day ->
        container.write { dao().updateBook(book.copy(finished = day, started = book.started?.coerceAtMost(day), added = book.added.coerceAtMost(day))) }
        redating = false
    }
    if (restarting) app.familiar.ui.components.DateTimeDialog(book.started ?: book.finished ?: book.added, { restarting = false }, time = false) { day ->
        val start = if (book.shelfOf == Shelf.DONE && book.finished != null) day.coerceAtMost(book.finished) else day
        container.write { dao().updateBook(book.copy(started = start, added = book.added.coerceAtMost(start))) }
        restarting = false
    }
    if (quoting) QuoteDialog(book, null, { quoting = false }, page = if (book.shelfOf == Shelf.READING && !book.audio) book.page else 0) { text, page, _ ->
        container.write { dao().insertQuote(app.familiar.data.Quote(bookId = book.id, text = text, page = page, at = System.currentTimeMillis())) }
    }
    if (rereading) ConfirmDialog(
        title = stringResource(R.string.reread_title),
        text = stringResource(R.string.reread_text),
        confirm = stringResource(R.string.reread),
        onConfirm = { container.write { app.familiar.data.Library.reread(dao(), book) } },
        onDismiss = { rereading = false },
    )
    // Where the book really is; the sitting that finished it began on the likeliest page.
    if (unfinishing) {
        val from = data.readings.filter { it.bookId == book.id && it.finishedBook }.maxByOrNull { it.end }?.fromPage ?: 0
        if (book.pages > 0) app.familiar.ui.components.NumberDialog(
            title = stringResource(if (book.audio) R.string.unfinish_minute else R.string.unfinish_page),
            value = from, range = 0..(book.pages - 1), suffix = null, onDismiss = { unfinishing = false },
        ) { p -> container.write { app.familiar.data.Library.unfinish(dao(), book, p) } }
        else app.familiar.ui.components.ConfirmDialog(
            title = stringResource(R.string.unfinish_title), text = stringResource(R.string.unfinish_text),
            confirm = stringResource(R.string.unfinish),
            onConfirm = { container.write { app.familiar.data.Library.unfinish(dao(), book, book.page) } },
            onDismiss = { unfinishing = false },
        )
    }
    if (abandoning) AbandonDialog({ abandoning = false }) { why ->
        container.write { dao().updateBook(book.copy(shelf = Shelf.ABANDONED.name, finished = System.currentTimeMillis(), note = why.ifBlank { book.note })) }
        abandoning = false
    }
    if (deleting) ConfirmDialog(
        title = stringResource(R.string.delete_book_title),
        text = stringResource(R.string.delete_book_text),
        confirm = stringResource(R.string.delete),
        danger = true,
        onConfirm = { container.write { dao().removeBook(book) }; go.back() },
        onDismiss = { deleting = false },
    )
}

private const val NL = "\n"

/** "Not going to finish it": asks, gently and without insisting, why, for the reader's own memory. */
@Composable
private fun AbandonDialog(onDismiss: () -> Unit, onAbandon: (String) -> Unit) {
    var why by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = U.c.bg,
        title = { Text(stringResource(R.string.abandon_title), style = UType.Strong) },
        text = {
            Column {
                Text(stringResource(R.string.abandon_text), style = UType.Sub)
                Spacer(Modifier.height(10.dp))
                UTextField(why, { why = it.take(NOTE_MAX) }, placeholder = stringResource(R.string.abandon_hint), minLines = 2)
            }
        },
        confirmButton = { TextButton(onClick = { onAbandon(why.trim()) }) { Text(stringResource(R.string.abandon), color = U.c.accent, style = UType.Button) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = U.c.muted, style = UType.Button) } },
    )
}

/** The reader's note on a book, kept once they say so. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun NoteField(note: String, onSave: (String) -> Unit) {
    var text by remember(note) { mutableStateOf(note) }
    // It sits at the very bottom of the page: while it is being written in, it and its Save stay above the keyboard,
    // as the keyboard comes up and as each new line pushes it lower.
    val view = remember { androidx.compose.foundation.relocation.BringIntoViewRequester() }
    var focused by remember { mutableStateOf(false) }
    val ime = androidx.compose.foundation.layout.WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current)
    LaunchedEffect(focused, ime, text) {
        if (focused) {
            androidx.compose.runtime.withFrameNanos { }
            view.bringIntoView()
        }
    }
    Column(Modifier.bringIntoViewRequester(view)) {
        UTextField(
            text, { text = it.take(NOTE_MAX) }, placeholder = stringResource(R.string.note_hint), minLines = 2,
            modifier = Modifier.onFocusChanged { focused = it.isFocused },
        )
        if (text.trim() != note) Row {
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { onSave(text.trim()) }) { Text(stringResource(R.string.save), color = U.c.accent, style = UType.Button) }
        }
    }
}

private const val NOTE_MAX = 500

/** Lines of a book's description shown before it is tapped open. */
private const val ABOUT_LINES = 4

/** A small tile with an icon over a word, for the actions after the main one. */
@Composable
private fun ActionTile(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).background(U.c.surface2).clickable(onClick = onClick).padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, null, tint = U.c.ink, modifier = Modifier.size(22.dp))
        Text(label, style = UType.Muted.copy(color = U.c.ink), maxLines = 2, modifier = Modifier.padding(top = 4.dp))
    }
}

/** Another day for a sitting (#116): a calendar up to today. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun MoveSitting(r: app.familiar.data.Reading, onDismiss: () -> Unit, onDelete: () -> Unit, onPick: (java.time.LocalDate) -> Unit) {
    var asking by remember { mutableStateOf(false) }
    if (asking) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { asking = false },
            text = { Text(stringResource(R.string.sitting_delete_q)) },
            confirmButton = { androidx.compose.material3.TextButton(onClick = onDelete) { Text(stringResource(R.string.sitting_delete), color = U.c.danger) } },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { asking = false }) { Text(stringResource(android.R.string.cancel)) } },
        )
        return
    }
    val zone = java.time.ZoneId.systemDefault()
    val utc = java.time.ZoneOffset.UTC
    val today = java.time.LocalDate.now(zone)
    val was = java.time.Instant.ofEpochMilli(r.end).atZone(zone).toLocalDate()
    val hi = today.atStartOfDay(utc).toInstant().toEpochMilli()
    val state = androidx.compose.material3.rememberDatePickerState(
        initialSelectedDateMillis = was.atStartOfDay(utc).toInstant().toEpochMilli(),
        selectableDates = object : androidx.compose.material3.SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= hi
            override fun isSelectableYear(year: Int) = year <= today.year
        },
    )
    androidx.compose.material3.DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = {
                state.selectedDateMillis?.let { onPick(java.time.Instant.ofEpochMilli(it).atZone(utc).toLocalDate()) } ?: onDismiss()
            }) { Text(stringResource(R.string.sitting_move)) }
        },
        dismissButton = {
            // Deleting a sitting logged by mistake (#136).
            Row {
                androidx.compose.material3.TextButton(onClick = { asking = true }) { Text(stringResource(R.string.sitting_delete), color = U.c.danger) }
                androidx.compose.material3.TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) }
            }
        },
    ) { androidx.compose.material3.DatePicker(state, title = { Text(stringResource(R.string.sitting_move_title), modifier = Modifier.padding(start = 24.dp, top = 16.dp)) }) }
}
