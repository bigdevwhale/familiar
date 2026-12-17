package app.familiar.ui.books

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.familiar.R
import app.familiar.container
import app.familiar.data.Book
import app.familiar.data.Quote
import app.familiar.ui.FamiliarData
import app.familiar.ui.Go
import app.familiar.ui.components.BookCover
import app.familiar.ui.components.SoftButton
import app.familiar.ui.components.TopBar
import app.familiar.ui.components.UCard
import app.familiar.ui.components.UTextField
import app.familiar.ui.hm
import app.familiar.ui.share.Cards
import app.familiar.ui.theme.U
import app.familiar.ui.theme.UType

const val QUOTE_MAX = 1_000

/** Where a quote stands in its book: "p. 42", or the time for an audiobook; empty when not said. */
@Composable
fun quotePlace(q: Quote, book: Book?): String = when {
    q.page <= 0 -> ""
    book?.audio == true -> hm(q.page)
    else -> stringResource(R.string.quote_page, q.page)
}

/** The album of quotes: every line copied out, newest first, or only those of the book [bookId]. */
@Composable
fun QuotesScreen(bookId: Long, data: FamiliarData, go: Go) {
    val context = LocalContext.current
    val container = context.container
    val only = data.book(bookId)
    // Quotes and the reader's notes, each on its own tab (#144); starred quotes can be shown alone, and one at random.
    var tab by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(0) }
    var favOnly by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    val allQuotes = if (only != null) data.quotes.filter { it.bookId == only.id } else data.quotes
    val notes = if (only != null) data.notes.filter { it.bookId == only.id } else data.notes
    val quotes = if (tab == 1) emptyList() else if (favOnly) allQuotes.filter { it.fav } else allQuotes
    var luck by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(0) }
    val lucky = remember(allQuotes.size, luck) { allQuotes.takeIf { it.size >= 2 }?.let { l -> l[Math.floorMod((luck * 7919 + System.nanoTime() / 1000).toInt(), l.size)] } }
    var editing by remember { mutableStateOf<Quote?>(null) }
    var adding by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(U.screen).statusBarsPadding()) {
        TopBar(stringResource(R.string.quotes_notes), { go.back() }) {
            if (only != null) IconButton(onClick = { adding = true }) { Icon(Icons.Rounded.Add, stringResource(if (tab == 1) R.string.note_add else R.string.quote_add), tint = U.c.muted) }
        }
        LazyColumn(contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 32.dp)) {
            item {
                Column(Modifier.padding(bottom = 12.dp)) {
                    Text(if (only != null) only.title else stringResource(if (tab == 1) R.string.notes_text else R.string.quotes_text), style = UType.Sub)
                    Spacer(Modifier.height(10.dp))
                    app.familiar.ui.components.Segmented(listOf(0, 1), tab, { t -> if (t == 0) stringResource(R.string.quotes_n, allQuotes.size) else stringResource(R.string.notes_n, notes.size) }, { tab = it })
                    if (tab == 0 && lucky != null && !favOnly) {
                        // A line out of the album, a different one at each tap.
                        Spacer(Modifier.height(12.dp))
                        Column(Modifier.fillMaxWidth().clip(U.RMd).background(U.c.goldSoft).clickable { luck++ }.padding(14.dp)) {
                            Text(stringResource(R.string.quote_random), style = UType.Small.copy(color = U.c.gold))
                            Spacer(Modifier.height(6.dp))
                            Text(stringResource(R.string.quote_marks, lucky.text), style = UType.Quote, maxLines = 8, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                            data.book(lucky.bookId)?.let { b -> Text(listOf(b.author, b.title).filter { it.isNotBlank() }.joinToString(", "), style = UType.Small.copy(color = U.c.muted), modifier = Modifier.padding(top = 6.dp)) }
                            Text(stringResource(R.string.quote_random_more), style = UType.Small.copy(color = U.c.gold), modifier = Modifier.padding(top = 6.dp))
                        }
                    }
                    if (tab == 0 && allQuotes.any { it.fav }) Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        app.familiar.ui.components.Chip(stringResource(R.string.quotes_all_chip), !favOnly, { favOnly = false })
                        app.familiar.ui.components.Chip("★ " + stringResource(R.string.quotes_fav), favOnly, { favOnly = true }, U.c.gold)
                    }
                    if (tab == 1 && notes.isEmpty()) {
                        Spacer(Modifier.height(18.dp))
                        Text(stringResource(R.string.notes_empty), style = UType.Muted)
                        if (only != null) SoftButton(stringResource(R.string.note_add), { adding = true }, Modifier.fillMaxWidth().padding(top = 14.dp), icon = Icons.Rounded.Add)
                    }
                    if (tab == 0 && quotes.isEmpty()) {
                        Spacer(Modifier.height(18.dp))
                        Icon(Icons.Rounded.FormatQuote, null, tint = U.c.faint, modifier = Modifier.size(40.dp))
                        Text(stringResource(R.string.quotes_empty), style = UType.Muted, modifier = Modifier.padding(top = 6.dp))
                        if (only != null) SoftButton(stringResource(R.string.quote_add), { adding = true }, Modifier.fillMaxWidth().padding(top = 14.dp), icon = Icons.Rounded.Add)
                        else PickBook(data, go)
                    }
                }
            }
            items(quotes, key = { it.id }) { q ->
                val book = data.book(q.bookId)
                val place = quotePlace(q, book)
                UCard(Modifier.padding(bottom = 10.dp)) {
                    Text(stringResource(R.string.quote_marks, q.text), style = UType.Quote)
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (book != null && only == null) {
                            BookCover(book, Modifier.width(26.dp).height(38.dp), small = true, bare = true)
                            Spacer(Modifier.width(10.dp))
                        }
                        Column(Modifier.weight(1f)) {
                            if (book != null && only == null) Text(book.title, style = UType.Small.copy(color = U.c.ink), maxLines = 1)
                            Text(
                                listOfNotNull(book?.author?.takeIf { it.isNotBlank() && only == null }, place.takeIf { it.isNotBlank() }).joinToString(" · "),
                                style = UType.Small.copy(color = U.c.muted), maxLines = 1,
                            )
                        }
                        // A favourite to find again (from the other copy), beside the card and the menu.
                        IconButton(onClick = { container.write { dao().updateQuote(q.copy(fav = !q.fav)) } }) {
                            Icon(if (q.fav) Icons.Rounded.Star else Icons.Rounded.StarBorder, stringResource(R.string.quotes_fav), tint = if (q.fav) U.c.gold else U.c.muted, modifier = Modifier.size(20.dp))
                        }
                        TextButton(onClick = { go.share(Cards.Kind.QUOTE, q.id) }) {
                            Text(stringResource(R.string.quote_card), color = U.c.accent)
                        }
                        Box {
                            var menu by remember { mutableStateOf(false) }
                            IconButton(onClick = { menu = true }) {
                                Icon(Icons.Rounded.MoreVert, stringResource(R.string.quote_actions), tint = U.c.muted)
                            }
                            DropdownMenu(menu, { menu = false }, containerColor = U.c.bg) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.edit), style = UType.Body) },
                                    onClick = { menu = false; editing = q },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.share_as_text), style = UType.Body) },
                                    onClick = {
                                        menu = false
                                        val by = listOfNotNull(book?.author?.takeIf { it.isNotBlank() }, book?.title).joinToString(", ")
                                        val text = context.getString(R.string.quote_marks, q.text) + if (by.isNotBlank()) "\n— $by" else ""
                                        context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null))
                                    },
                                )
                            }
                        }
                    }
                }
            }
            // The notes: the reader's own words, with a picture if there is one.
            if (tab == 1) items(notes, key = { it.id }) { q ->
                val book = data.book(q.bookId)
                UCard(Modifier.padding(bottom = 10.dp), onClick = { editing = q }) {
                    if (q.text.isNotBlank()) Text(q.text, style = UType.Body)
                    if (q.picture.isNotBlank()) NotePicture(q.picture, Modifier.fillMaxWidth().padding(top = 8.dp))
                    Text(
                        listOfNotNull(book?.title?.takeIf { only == null }, quotePlace(q, book).takeIf { it.isNotBlank() }).joinToString(" · "),
                        style = UType.Small.copy(color = U.c.muted), maxLines = 1, modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
        }
    }
    if (adding && only != null) QuoteDialog(only, null, { adding = false }, note = tab == 1) { text, page, picture ->
        container.write { dao().insertQuote(Quote(bookId = only.id, text = text, page = page, at = System.currentTimeMillis(), note = tab == 1, picture = picture)) }
    }
    editing?.let { q ->
        QuoteDialog(
            data.book(q.bookId), q, { editing = null },
            onDelete = { container.write { dao().deleteQuote(q) } },
        ) { text, page, picture -> container.write { dao().updateQuote(q.copy(text = text, page = page, picture = if (q.note) picture else q.picture)) } }
    }
}

/**
 * Copies a line out of [book] (or mends [quote]): the words, and the page they are on if you care to say;
 * [page] is offered for a new one (the page the ritual is on). A note can carry a picture too (#100):
 * a hero, a map; [onSave] gets the words, the page and the picture's address (empty for none).
 */
@Composable
fun QuoteDialog(book: Book?, quote: Quote?, onDismiss: () -> Unit, page: Int = 0, onDelete: (() -> Unit)? = null, note: Boolean = quote?.note ?: false, onSave: (String, Int, String) -> Unit) {
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var text by remember { mutableStateOf(quote?.text.orEmpty()) }
    var at by remember { mutableStateOf((quote?.page ?: page).takeIf { it > 0 }?.toString().orEmpty()) }
    var picture by remember { mutableStateOf(quote?.picture.orEmpty()) }
    val pick = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { app.familiar.data.Covers.importPicked(context, uri)?.let { picture = it } }
    }
    // A note may be a picture alone; a quote needs its words.
    val ok = text.isNotBlank() || note && picture.isNotBlank()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = U.c.bg,
        title = { Text(stringResource(if (note) (if (quote == null) R.string.note_add else R.string.note_edit) else if (quote == null) R.string.quote_add else R.string.quote_edit), style = UType.Strong) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (book != null) Text(book.title, style = UType.Small.copy(color = U.c.muted), maxLines = 1, modifier = Modifier.padding(bottom = 8.dp))
                UTextField(text, { text = it.take(QUOTE_MAX) }, placeholder = stringResource(if (note) R.string.reading_note_hint else R.string.quote_hint), minLines = 4)
                // An audiobook has no pages to point at.
                if (book?.audio != true) {
                    Spacer(Modifier.height(8.dp))
                    UTextField(at, { at = it.filter(Char::isDigit).take(5) }, placeholder = stringResource(R.string.page_short), number = true)
                }
                if (note) {
                    Spacer(Modifier.height(8.dp))
                    if (picture.isNotBlank()) {
                        NotePicture(picture, Modifier.fillMaxWidth())
                        Row {
                            TextButton(onClick = { pick.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                                Text(stringResource(R.string.note_picture_change), color = U.c.accent, style = UType.Button)
                            }
                            TextButton(onClick = { picture = "" }) { Text(stringResource(R.string.note_picture_remove), color = U.c.muted, style = UType.Button) }
                        }
                    } else SoftButton(
                        stringResource(R.string.note_picture_add),
                        { pick.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        Modifier.fillMaxWidth(), icon = Icons.Rounded.Image,
                    )
                }
                if (onDelete != null) TextButton(onClick = { onDelete(); onDismiss() }) { Text(stringResource(R.string.delete), color = U.c.danger, style = UType.Button) }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (ok) { onSave(text.trim(), at.toIntOrNull() ?: 0, if (note) picture else ""); onDismiss() } }, enabled = ok) {
                Text(stringResource(R.string.save), color = if (ok) U.c.accent else U.c.faint, style = UType.Button)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = U.c.muted, style = UType.Button) } },
    )
}

/** A picture put with a note (#100), as wide as it's given and no taller than a good part of the screen. */
@Composable
fun NotePicture(url: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val img by androidx.compose.runtime.produceState(app.familiar.data.Covers.cached(url), url) { value = app.familiar.data.Covers.load(context, url) }
    img?.let {
        androidx.compose.foundation.Image(
            it, null,
            modifier.heightIn(max = 280.dp).clip(U.RMd),
            contentScale = androidx.compose.ui.layout.ContentScale.Fit,
        )
    }
}

@Composable
private fun PickBook(data: FamiliarData, go: Go) {
    var open by remember { mutableStateOf(false) }
    val books = data.books.filter { it.shelfOf != app.familiar.data.Shelf.WANT }
    SoftButton(
        stringResource(if (books.isEmpty()) R.string.book_add else R.string.quote_pick_book),
        { if (books.isEmpty()) go.editBook() else open = true },
        Modifier.fillMaxWidth().padding(top = 14.dp), icon = Icons.Rounded.Add,
    )
    if (open) AlertDialog(
        onDismissRequest = { open = false },
        containerColor = U.c.bg,
        title = { Text(stringResource(R.string.quote_pick_book), style = UType.Title) },
        text = {
            LazyColumn(Modifier.heightIn(max = 400.dp)) {
                items(books, key = { it.id }) { book ->
                    TextButton(onClick = { open = false; go.book(book.id) }, modifier = Modifier.fillMaxWidth()) {
                        Text(book.title, style = UType.Body, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { open = false }) { Text(stringResource(R.string.cancel), color = U.c.accent) } },
    )
}
