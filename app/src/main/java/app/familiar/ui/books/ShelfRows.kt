package app.familiar.ui.books

import androidx.compose.material3.Text
import app.familiar.ui.components.Segmented
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.familiar.R
import app.familiar.data.Book
import app.familiar.data.Pose
import app.familiar.data.Settings
import app.familiar.ui.books
import app.familiar.ui.components.Chip
import app.familiar.ui.components.SoftButton
import app.familiar.ui.theme.U
import app.familiar.ui.theme.UType

// Budget the captured PNG by device pixels. The library itself can contain any number of rows.
@Composable
internal fun cardCapacity(rows: List<List<Spines.Group>>, zoom: Int): Int {
    val density = LocalDensity.current
    val width = (LocalConfiguration.current.screenWidthDp * density.density).coerceAtLeast(1f)
    val limit = minOf(4096f, 8_000_000f / width)
    val height = remember(rows) {
        rows.maxOf { row -> row.maxOf { group -> group.pieces.maxOf { p ->
            when {
                p.ornament != null -> 96
                p.pose == Pose.LIE -> p.books.sumOf { Spines.width(it) + 2 }
                else -> Spines.height(p.books.first())
            }
        } } }
    }
    // Allow for a two-line series label below the board, including large system fonts.
    val px = (maxOf(164, height) + 48 + 32 * density.fontScale) * zoom / 100f * density.density
    return ((limit - 16 * density.density) / px).toInt().coerceIn(1, rows.size)
}

/** A hand-built stack moves as a unit. Loose piles can be divided at any volume. */
internal fun rowStarts(row: List<Spines.Group>): List<Book> =
    row.flatMap { it.books }.distinctBy { it.pile.ifEmpty { "book:${it.id}" } }

/** Redistribute the current selection in reading order without touching hidden shelves. */
internal fun balancedBreaks(rows: List<List<Spines.Group>>, previous: Set<String>, requested: Int): Set<String> {
    val books = rows.flatMap(::rowStarts)
    val visible = rows.flatten().flatMap { it.books }.mapTo(mutableSetOf()) { it.id.toString() }
    val count = requested.coerceIn(1, books.size.coerceAtLeast(1))
    val small = books.size / count
    val extra = books.size % count
    val starts = (1 until count).map { i -> books[i * small + minOf(i, extra)].id.toString() }
    return previous - visible + starts
}

/** Never save a row count that the shelf would immediately wrap again at minimum zoom. */
private fun fitRows(rows: List<List<Spines.Group>>, settings: Settings, breaks: Set<String>, width: Int, count: Int): Settings? {
    val groups = rows.flatten()
    val pieces = Spines.groups(
        groups.flatMap { it.books }, cycles = groups.any { it.name.isNotEmpty() },
        decor = Decor.parse(settings.shelfDecor), breaks = breaks.mapNotNull { it.toLongOrNull() }.toSet(),
    )
    val layout = Spines.planks(pieces, Int.MAX_VALUE / 2)
    if (layout.size != count) return null
    // Rows swiped sideways may be as long as they like.
    if (settings.shelfWide) return settings.copy(shelfBreaks = breaks)
    val widest = layout.maxOfOrNull { row ->
        row.sumOf { it.width } + (row.size - 1) * Spines.GROUP_GAP
    } ?: 0
    val fit = (width * 100 / (widest + 12)).coerceIn(Spines.ZOOM)
    val zoom = minOf(settings.shelfZoom, fit)
    if (Spines.planks(pieces, Spines.room(width, zoom)).size != count) return null
    return settings.copy(shelfZoom = zoom, shelfBreaks = breaks)
}

internal fun arrangeRows(rows: List<List<Spines.Group>>, settings: Settings, requested: Int, width: Int): Settings? =
    fitRows(rows, settings, balancedBreaks(rows, settings.shelfBreaks, requested), width, requested)

/** Remove just one boundary, joining the selected row to the preceding row (the first joins the second). */
internal fun mergeRow(rows: List<List<Spines.Group>>, settings: Settings, selected: Int, width: Int): Settings? {
    if (rows.size < 2 || selected !in rows.indices) return null
    val join = maxOf(1, selected)
    // Keep the other rows in place even when a smaller zoom would otherwise repack them.
    val breaks = settings.shelfBreaks.toMutableSet()
    rows.forEachIndexed { index, row ->
        if (index == 0) return@forEachIndexed
        val books = row.flatMap { it.books }
        if (index == join) {
            books.forEach { breaks.remove(it.id.toString()) }
        } else if (books.none { it.id.toString() in breaks }) {
            books.firstOrNull()?.let { breaks.add(it.id.toString()) }
        }
    }
    return fitRows(rows, settings, breaks, width, rows.size - 1)
}

@Composable
internal fun RowControls(
    settings: Settings,
    rows: List<List<Spines.Group>>,
    selected: Int,
    together: Boolean,
    update: ((Settings) -> Settings) -> Unit,
    showAll: (Int) -> Unit,
) {
    val visible = if (together) rows else listOf(rows[selected])
    val width = LocalConfiguration.current.screenWidthDp - 36
    val context = LocalContext.current
    fun applyLayout(plan: Settings?, focus: Int) {
        if (plan == null) {
            Toast.makeText(context, R.string.row_no_room, Toast.LENGTH_LONG).show()
            return
        }
        update { it.copy(shelfZoom = plan.shelfZoom, shelfBreaks = plan.shelfBreaks) }
        showAll(focus)
    }
    var splitting by rememberSaveable { mutableStateOf(false) }
    var redo by remember { mutableStateOf<Int?>(null) }
    val starts = visible.map(::rowStarts)
    // A new row starts at a book of the chosen row, the one framed in the preview.
    val options = rowStarts(rows[selected]).drop(1)
    val visibleBooks = visible.flatten().flatMap { it.books }
    val marked = visibleBooks.filter { it.id.toString() in settings.shelfBreaks }

    // Rows as wide as the screen, or set by hand and swiped sideways when longer. Going sideways keeps the rows as
    // they are: each starts where it starts now. Coming back splits a row longer than the screen where the screen
    // ends, each part a row of its own (so laying the rows out later never shrinks the shelf to fit a long one);
    // when there are such rows, after saying so.
    val room = Spines.room(width, settings.shelfZoom)
    val long = rows.count { Spines.span(it) > room + 12 }
    var fitting by remember { mutableStateOf(false) }
    fun fit() = update { s ->
        val parts = rows.flatMap { row -> Spines.planks(row, room) }
        val starts = parts.drop(1).mapNotNull { row -> row.flatMap { it.books }.firstOrNull()?.id?.toString() }
        s.copy(shelfOptions = s.shelfOptions - "wide", shelfBreaks = s.shelfBreaks + starts)
    }
    Segmented(listOf(false, true), settings.shelfWide, {
        stringResource(if (it) R.string.row_wide else R.string.row_fit)
    }, { wide ->
        if (wide == settings.shelfWide) Unit
        else if (wide) update { s ->
            val starts = rows.drop(1).mapNotNull { row -> row.flatMap { it.books }.firstOrNull()?.id?.toString() }
            s.copy(shelfOptions = s.shelfOptions + ("wide" to "1"), shelfBreaks = s.shelfBreaks + starts)
        }
        else if (long > 0) fitting = true
        else fit()
    }, Modifier.fillMaxWidth())
    if (fitting) AlertDialog(
        onDismissRequest = { fitting = false }, containerColor = U.c.bg,
        title = { Text(stringResource(R.string.row_split_title), style = UType.Title) },
        text = { Text(pluralStringResource(R.plurals.row_split_text, long, long), style = UType.Body) },
        confirmButton = {
            TextButton(onClick = { fitting = false; fit() }) { Text(stringResource(R.string.row_split_yes), style = UType.Button, color = U.c.accent) }
        },
        dismissButton = { TextButton(onClick = { fitting = false }) { Text(stringResource(R.string.cancel), style = UType.Button, color = U.c.accent) } },
    )
    Text(stringResource(if (settings.shelfWide) R.string.row_wide_hint else R.string.row_fit_hint), style = UType.Muted)
    if (rows.size > 1) {
        val join = maxOf(1, selected)
        val label = if (rows.size == 2) stringResource(R.string.row_merge_two)
            else stringResource(R.string.row_merge, join, join + 1)
        SoftButton(label, {
            applyLayout(mergeRow(rows, settings, selected, width), join - 1)
        }, Modifier.fillMaxWidth(), icon = Icons.Rounded.Remove)
    }

    // The size of the whole shelf is with the books' size, under «Shelf» (StyleControls).
    if (together && starts.sumOf { it.size } >= 2) {
        val maximum = starts.sumOf { it.size }
        val divisions = visible.size
        fun distribute(n: Int) {
            if (marked.isNotEmpty()) redo = n
            else applyLayout(arrangeRows(rows, settings, n, width), selected.coerceAtMost(n - 1))
        }
        // Laying every book out again loses the rows set by hand: say so first.
        redo?.let { n ->
            AlertDialog(
                onDismissRequest = { redo = null }, containerColor = U.c.bg,
                title = { Text(stringResource(R.string.row_redo_title, n), style = UType.Title) },
                text = { Text(stringResource(R.string.row_redo_text), style = UType.Body) },
                confirmButton = {
                    TextButton(onClick = {
                        redo = null
                        applyLayout(arrangeRows(rows, settings, n, width), selected.coerceAtMost(n - 1))
                    }) { Text(stringResource(R.string.row_redo_yes), style = UType.Button, color = U.c.accent) }
                },
                dismissButton = { TextButton(onClick = { redo = null }) { Text(stringResource(R.string.cancel), style = UType.Button, color = U.c.accent) } },
            )
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.row_balance), style = UType.Strong, modifier = Modifier.weight(1f))
            IconButton(onClick = { distribute(divisions - 1) }, enabled = divisions > 1) {
                Icon(Icons.Rounded.Remove, stringResource(R.string.row_less), tint = if (divisions > 1) U.c.accent else U.c.faint)
            }
            Text(divisions.toString(), style = UType.Strong)
            IconButton(onClick = { distribute(divisions + 1) }, enabled = divisions < maximum) {
                Icon(Icons.Rounded.Add, stringResource(R.string.row_more), tint = if (divisions < maximum) U.c.accent else U.c.faint)
            }
        }
        Text(stringResource(R.string.row_balance_hint, books(visibleBooks.size)), style = UType.Muted)
    }
    if (options.isNotEmpty()) {
        SoftButton(stringResource(R.string.row_add), { splitting = true }, Modifier.fillMaxWidth(), icon = Icons.Rounded.Add)
    } else if (rows.size == 1) {
        Text(stringResource(R.string.row_need_books), style = UType.Muted)
    }
    if (marked.isNotEmpty() && rows.size > 2 && together) {
        Text(stringResource(R.string.row_unset_hint), style = UType.Muted)
        TextButton(onClick = {
            val ids = marked.map { it.id.toString() }.toSet()
            update { it.copy(shelfBreaks = it.shelfBreaks - ids) }
        }) { Text(stringResource(R.string.row_auto), style = UType.Button, color = U.c.accent) }
    }
    if (splitting && options.isNotEmpty()) AlertDialog(
        onDismissRequest = { splitting = false }, containerColor = U.c.bg,
        title = { Text(stringResource(R.string.row_pick), style = UType.Title) },
        text = {
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                items(options, key = { it.id }) { book ->
                    Column(Modifier.fillMaxWidth().clickable {
                        splitting = false
                        update { it.copy(shelfBreaks = it.shelfBreaks + book.id.toString()) }
                        showAll(selected)
                    }.padding(vertical = 12.dp)) {
                        Text(book.title, style = UType.Strong)
                        if (book.author.isNotBlank()) Text(book.author, style = UType.Muted)
                    }
                    HorizontalDivider(color = U.c.line)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { splitting = false }) { Text(stringResource(R.string.cancel), color = U.c.accent) }
        },
    )
}
