package app.familiar.ui.books

import androidx.compose.ui.zIndex
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.TabletAndroid
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.foundation.border
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Check
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material.icons.rounded.ViewWeek
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.familiar.R
import app.familiar.container
import app.familiar.data.Book
import app.familiar.data.Shelf
import app.familiar.domain.Genre
import app.familiar.domain.OwnGenre
import app.familiar.domain.Series
import app.familiar.ui.FamiliarData
import app.familiar.ui.Go
import app.familiar.ui.bookColor
import app.familiar.ui.bookGenre
import app.familiar.ui.books
import app.familiar.ui.components.Bar
import app.familiar.ui.components.BookCover
import app.familiar.ui.components.Chip
import app.familiar.ui.components.PrimaryButton
import app.familiar.ui.components.SectionTitle
import app.familiar.ui.components.UTextField
import app.familiar.ui.genreColor
import app.familiar.ui.genreName
import app.familiar.ui.locale
import app.familiar.ui.progressLabel
import app.familiar.ui.shelfName
import app.familiar.ui.theme.U
import app.familiar.ui.theme.UType
import kotlinx.coroutines.launch
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontStyle

@Composable
fun ShelfTab(data: FamiliarData, go: Go) {
    // Which shelf is open: everything, a built-in one, the cycles, or one of your own ("own:<name>").
    // it opens on the shelf picked in the settings (#94), Reading unless another is; a shelf of one's own since taken away falls back
    var fromLib by remember { mutableStateOf(false) }
    var view by rememberSaveable { mutableStateOf(data.settings.shelfStart.takeIf { s -> s.isNotEmpty() && (!s.startsWith(OWN) || s.removePrefix(OWN) in data.shelves) } ?: Shelf.READING.name) }
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    // Genre filters, one key per line (see Browse.genreKey).
    var genreKeys by rememberSaveable { mutableStateOf("") }
    var format by rememberSaveable { mutableStateOf(Format.ANY) }
    var stars by rememberSaveable { mutableIntStateOf(0) }
    // The cycle filtered by, its volumes then in order; empty for any.
    var cycle by rememberSaveable { mutableStateOf("") }
    var author by rememberSaveable { mutableStateOf("") }
    val browse = Browse.sorted(data.settings.shelfSort).copy(query = query, genres = genreKeys.split('\n').filter { it.isNotEmpty() }.toSet(), format = format, stars = stars, series = cycle, author = author)
    fun reset() { query = ""; genreKeys = ""; format = Format.ANY; stars = 0; cycle = ""; author = "" }

    // A shelf just made may not be in settings for a moment yet; it's still the one to show.
    val own = view.removePrefix(OWN).takeIf { view.startsWith(OWN) }
    val shelf: Shelf? = Shelf.entries.firstOrNull { it.name == view }
    val all = when {
        view == ALL -> data.books
        own != null -> data.books.filter { own in it.tagList }
        shelf == Shelf.READING -> data.books.filter { it.shelfOf == Shelf.READING || it.shelfOf == Shelf.PAUSED }
        shelf != null -> data.books.filter { it.shelfOf == shelf }
        else -> emptyList()
    }
    val loc = locale()
    val genreNames = Genre.entries.associateWith { genreName(it) }
    val list = remember(all, data.readings, browse, loc) { browse.apply(all, data.readings, pausedLast = shelf == Shelf.READING, locale = loc, genreNames = genreNames) }
    val cycles = remember(data.books, query) {
        Series.all(data.books).filter { c -> query.isBlank() || query.trim().lowercase().let { q -> q in c.name.lowercase() || c.books.any { q in it.title.lowercase() } } }
    }
    // Each tab keeps the view picked on it (#84); one never picked on shows the shelf as it was shown before.
    val tabView = data.settings.shelfViews[view]
    val spineMode = tabView?.let { it == View.SPINES.name } ?: data.settings.shelfSpines
    val listMode = (tabView?.let { it == View.LIST.name } ?: data.settings.shelfList) && !spineMode
    // The planks, packed for the width there is: the screen less the grid's side padding and the plank's own.
    val shelfWidth = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp - 36
    val zoom = data.settings.shelfZoom
    val room = Spines.room(shelfWidth, zoom)
    // A cycle's volumes stand together under its name, unless the shelf is narrowed to that one cycle.
    var studio by rememberSaveable { mutableStateOf(false) }
    var selected by rememberSaveable { mutableStateOf<Long?>(null) }
    var showRows by rememberSaveable { mutableStateOf(false) }
    var studioRow by rememberSaveable { mutableIntStateOf(0) }
    val grid = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    // The studio opens on the row being looked at, so a new figurine goes there and not always to the first (#158).
    fun openStudio(id: Long? = null, rows: Boolean = false) {
        val info = grid.layoutInfo
        val seen = info.visibleItemsInfo.filter { (it.key as? String)?.startsWith("plank:") == true }
        val row = seen.firstOrNull { it.offset.y >= info.viewportStartOffset } ?: seen.lastOrNull()
        studioRow = (row?.key as? String)?.removePrefix("plank:")?.toIntOrNull() ?: 0
        selected = id; showRows = rows; studio = true
    }
    val decor = remember(data.settings.shelfDecor) { Decor.parse(data.settings.shelfDecor) }
    val planks = remember(list, room, spineMode, studio, cycle, decor, data.settings.shelfScale, data.settings.shelfEven, data.settings.shelfBreaks, data.settings.shelfWide, view, cycles) {
        // On the cycles' tab the studio shows the cycles' books, each cycle together: only to dress them.
        if (view == CYCLES) { if (studio) Spines.planks(Spines.groups(cycles.flatMap { it.books }, cycles = true), room) else emptyList() }
        else if (spineMode || studio) Spines.planks(Spines.groups(list, cycles = cycle.isBlank(), decor = decor, breaks = data.settings.shelfBreaks.mapNotNull { it.toLongOrNull() }.toSet()),
            if (data.settings.shelfWide) Int.MAX_VALUE / 2 else room) else emptyList()
    }
    // This tab's look: its own, or the one the tabs share.
    val tabSettings = remember(data.settings, view) { data.settings.forTab(view) }
    val looks = remember(planks, tabSettings) {
        shelfLooks(tabSettings, planks.map { it.first().key })
    }
    val wallpaper = spineMode && view != CYCLES && looks.any { it.wall.isNotEmpty() }
    // Under a papered last row the wall goes on to the bottom of the screen (ShelfWallTail).
    val wallTail = wallpaper && looks.lastOrNull()?.wall?.isNotEmpty() == true
    var lastRowHeight by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    // The book held down on the shelf of spines, to change how it stands and looks; the plank held, to decorate it.
    var holding by remember { mutableStateOf<Long?>(null) }
    val floating = remember(planks, decor, room, data.settings.shelfOptions) {
        floatingByRow(planks, decor, room + 12, data.settings)
    }
    val container = androidx.compose.ui.platform.LocalContext.current.container
    val drag = remember { ShelfDrag() }
    // One cycle picked stands in volume order, whatever is dragged.
    drag.movable = view != CYCLES && cycle.isBlank()
    drag.onHold = { holding = it.id }
    drag.onThingHold = { openStudio(it.id) }
    // A thing put down by a book stands after it, or after the one before it.
    drag.onThingDrop = { o, by, after ->
        val shown = planks.flatten().flatMap { it.books }
        val i = shown.indexOfFirst { it.id == by.id }
        val anchor = if (after) by.id else shown.getOrNull(i - 1)?.id ?: 0L
        container.scope.launch {
            container.settings.update { s -> s.copy(shelfDecor = Decor.encode(Decor.parse(s.shelfDecor).map { if (it.id == o.id) it.copy(after = anchor) else it })) }
        }
    }
    // A free figurine goes wherever it's put, on any row (#158).
    val context = androidx.compose.ui.platform.LocalContext.current
    drag.onFreeDrop = { o, key, left, base ->
        val put = ShelfMove.putThing(planks, floating, data.settings, room + 12, o, key, left, base)
        if (put == null) android.widget.Toast.makeText(context, R.string.studio_full, android.widget.Toast.LENGTH_SHORT).show()
        else container.scope.launch { container.settings.update { s -> s.copy(shelfDecor = Decor.put(s.shelfDecor, put, put.key)) } }
    }
    drag.beside = { b, by, after -> ShelfMove.beside(planks, b, by, after) }
    drag.onDrop = { b, by, after ->
        ShelfMove.of(planks, b, by, after)?.let { move ->
            val places = move.places(data.books)
            val was = data.books.associateBy { it.id }
            val manual = browse.sort == Sort.MANUAL
            container.write {
                // All at once: one by one, the shelf was drawn in every half-made order on the way (#160).
                dao().updateBooks(places.filter { it != was[it.id] })
                container.settings.update { s -> move.keepRows(s).let { if (manual) it else it.copy(shelfSort = Sort.MANUAL.name) } }
            }
        }
    }
    // Carried near the top or bottom, the shelf scrolls, faster the nearer.
    val gridSpan = remember { floatArrayOf(0f, 0f) }
    CarryScroll(drag, { gridSpan[0] to gridSpan[1] }) { grid.scrollBy(it) }
    var adding by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<String?>(null) }
    var removing by remember { mutableStateOf<String?>(null) }
    var filtering by remember { mutableStateOf(false) }
    var changingGenre by remember { mutableStateOf<OwnGenre?>(null) }
    var removingGenre by remember { mutableStateOf<OwnGenre?>(null) }
    // The one own genre filtered by, to rename or delete it right here.
    val oneOwn = browse.genres.singleOrNull()?.let { k -> data.genres.firstOrNull { Browse.genreKey(it) == k } }
    // The tabs in the order they stand, so a swipe sideways goes to the one beside (#45).
    val tabs = listOf(ALL, Shelf.READING.name, Shelf.WANT.name, Shelf.DONE.name) +
        listOfNotNull(Shelf.ABANDONED.name.takeIf { a -> view == a || data.books.any { it.shelfOf == Shelf.ABANDONED } }) +
        listOf(CYCLES) + data.shelves.map { OWN + it }
    // Several books picked at once, to put on the reader's own shelves together (#74).
    val picked = remember { androidx.compose.runtime.mutableStateListOf<Long>() }
    var shelving by remember { mutableStateOf(false) }
    fun pick(id: Long) { if (id in picked) picked.remove(id) else picked.add(id) }
    val swipe = with(androidx.compose.ui.platform.LocalDensity.current) { 80.dp.toPx() }
    androidx.compose.runtime.CompositionLocalProvider(LocalShelfDrag provides drag) {
    Carrying(drag, Modifier.fillMaxSize(), zoom) {
        LazyVerticalGrid(
            GridCells.Fixed(3),
            Modifier.fillMaxSize().statusBarsPadding()
                // Sideways across the shelf, tabs and chips included: the next tab or the one before. A book being carried
                // doesn't count.
                .pointerInput(tabs, view) {
                    var moved = 0f
                    detectHorizontalDragGestures(onDragStart = { moved = 0f }, onDragEnd = {
                        val i = tabs.indexOf(view)
                        val next = when {
                            moved < -swipe -> i + 1
                            moved > swipe -> i - 1
                            else -> i
                        }
                        if (i >= 0 && next != i && next in tabs.indices) view = tabs[next]
                    }) { change, amount -> change.consume(); moved += amount }
                }
                .onGloballyPositioned { c -> c.boundsInRoot().let { r -> gridSpan[0] = r.top; gridSpan[1] = r.height } },
            state = grid,
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = if (wallTail) 0.dp else 96.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(if (wallpaper) 0.dp else if (listMode) 10.dp else 16.dp),
        ) {
            item(span = { GridItemSpan(3) }) {
                Column {
                    Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        var shelfMenu by remember { mutableStateOf(false) }
                        Box(Modifier.weight(1f)) {
                            Text(
                                stringResource(R.string.tab_shelf) + " ⌄", style = UType.Display,
                                modifier = Modifier.clickable(onClickLabel = stringResource(R.string.all_shelves)) { shelfMenu = true },
                            )
                            DropdownMenu(shelfMenu, { shelfMenu = false }, containerColor = U.c.bg) {
                                tabs.forEach { key ->
                                    val (name, count) = when {
                                        key == ALL -> stringResource(R.string.lib_all) to data.books.size
                                        key == CYCLES -> stringResource(R.string.cycles) to app.familiar.domain.Series.all(data.books).size
                                        key.startsWith(OWN) -> key.removePrefix(OWN).let { tag -> tag to data.books.count { tag in it.tagList } }
                                        else -> Shelf.valueOf(key).let { sh ->
                                            shelfName(sh) to data.books.count { it.shelfOf == sh || sh == Shelf.READING && it.shelfOf == Shelf.PAUSED }
                                        }
                                    }
                                    DropdownMenuItem(
                                        text = { Text("$name · $count", style = UType.Body, color = if (view == key) U.c.accent else U.c.ink) },
                                        onClick = { shelfMenu = false; reset(); view = key },
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("+ " + stringResource(R.string.shelf_new), style = UType.Button.copy(color = U.c.accent)) },
                                    onClick = { shelfMenu = false; adding = true },
                                )
                            }
                        }
                        IconButton(onClick = { searching = !searching; if (!searching) query = "" }) {
                            Icon(if (searching) Icons.Rounded.Close else Icons.Rounded.Search, stringResource(R.string.lib_search), tint = if (searching) U.c.accent else U.c.muted)
                        }
                        val canDecorate = if (view == CYCLES) cycles.isNotEmpty() else list.isNotEmpty()
                        if (spineMode && canDecorate) IconButton(onClick = { openStudio() }) {
                            Icon(Icons.Rounded.LocalFlorist, stringResource(R.string.studio_title), tint = U.c.accent)
                        }
                        fun chooseView(v: View) {
                            val tab = view
                            container.scope.launch { container.settings.update { it.copy(shelfViews = it.shelfViews + (tab to v.name)) } }
                        }
                        ViewMenu(if (spineMode) View.SPINES else if (listMode) View.LIST else View.COVERS,
                            if (canDecorate) { { chooseView(View.SPINES); openStudio() } } else null, ::chooseView)
                    }
                    if (searching) UTextField(query, { query = it.take(60) }, Modifier.padding(top = 6.dp), placeholder = stringResource(R.string.lib_search_hint))
                    Spacer(Modifier.height(8.dp))
                    // Which shelf: tabs, underlined when open, so they never look like the filters below.
                    // One line that scrolls sideways, all in one colour: a reader with many shelves of their own got half the
                    // screen of names. Every shelf, and a new one, is also in the menu under the title.
                    val tabRow = androidx.compose.foundation.lazy.rememberLazyListState()
                    LaunchedEffect(view, tabs) { tabs.indexOf(view).takeIf { it >= 0 }?.let { tabRow.animateScrollToItem((it - 1).coerceAtLeast(0)) } }
                    androidx.compose.foundation.lazy.LazyRow(state = tabRow, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        items(tabs.size, key = { tabs[it] }) { i ->
                            val key = tabs[i]
                            when {
                                key == ALL -> ShelfTabLabel(stringResource(R.string.lib_all), view == ALL, count = data.books.size) { view = ALL }
                                key == CYCLES -> ShelfTabLabel(stringResource(R.string.cycles), view == CYCLES, count = cycles.size.takeIf { query.isBlank() }) { view = CYCLES }
                                key.startsWith(OWN) -> key.removePrefix(OWN).let { n -> ShelfTabLabel(n, own == n, count = data.books.count { n in it.tagList }) { view = key } }
                                else -> Shelf.valueOf(key).let { sh ->
                                    // "Want to read" in full is long for a tab.
                                    ShelfTabLabel(if (sh == Shelf.WANT) stringResource(R.string.shelf_want_tab) else shelfName(sh), view == key,
                                        count = data.books.count { it.shelfOf == sh || sh == Shelf.READING && it.shelfOf == Shelf.PAUSED }) { view = key }
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = U.c.line)
                    val narrowed = browse.filters > 0 || query.isNotBlank()
                    // The familiar picks from Want to read, or from a shelf of the reader's own (#98); on the shelves also while a book
                    // is being read (#108, #105): a short one between the chapters of a long one.
                    // With a filter on, the familiar draws from what is shown (#139). A button among the shelf's tools,
                    // not a banner over the books.
                    val pickable = if (narrowed) list.filter { it.shelfOf == Shelf.WANT || own != null && it.shelfOf == Shelf.PAUSED } else emptyList()
                    val canPick = if (narrowed) pickable.size >= 2 && (shelf == Shelf.WANT || own != null)
                        else shelf == Shelf.WANT && all.size >= 2 || own != null && Lottery.pool(data.books, own).size >= 2
                    if (view != CYCLES) {
                        Spacer(Modifier.height(10.dp))
                        // How the shelf is shown: plain buttons with icons, then the filters that are on, as chips to take off.
                        // Wrapped, not scrolled, so no button is cut off at the edge; the count closes the line.
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp),
                            itemVerticalAlignment = Alignment.CenterVertically,
                        ) {
                            // The reader's own shelf: renaming and deleting it are one menu away, beside its order and filters.
                            if (own != null) OwnShelfMenu(onRename = { renaming = own }, onDelete = { removing = own })
                            if (spineMode && list.isNotEmpty()) {
                                ToolButton(Icons.Rounded.ViewWeek, stringResource(R.string.studio_rows) + " · $zoom%", true) {
                                    openStudio(rows = true)
                                }
                            }
                            SortChip(browse) { s -> container.scope.launch { container.settings.update { it.copy(shelfSort = s.saved) } } }
                            val n = browse.filters
                            ToolButton(Icons.Rounded.Tune, stringResource(R.string.lib_filter) + if (n > 0) " · $n" else "", n > 0) { filtering = true }
                            if (canPick) ToolButton(Icons.Rounded.Casino, stringResource(R.string.lottery_chip), true, U.c.gold) {
                                go.lottery(own.orEmpty(), pickable.map { it.id })
                            }
                            // The genres filtered by, each one tap away from going.
                            browse.genres.forEach { k ->
                                val o = data.genres.firstOrNull { Browse.genreKey(it) == k }
                                val g = Genre.entries.firstOrNull { Browse.genreKey(it) == k }
                                Chip("✕ " + (o?.name ?: g?.let { genreName(it) } ?: k), true, { genreKeys = (browse.genres - k).joinToString("\n") }, o?.let { Color(it.argb) } ?: g?.let { genreColor(it) } ?: U.c.accent)
                            }
                            if (author.isNotBlank()) Chip("✕ " + author.take(28), true, { author = "" }, U.c.gold)
                            if (cycle.isNotBlank()) Chip("✕ " + cycle.take(28), true, { cycle = "" }, U.c.gold)
                            if (browse.filters > 1 || browse.filters > 0 && query.isNotBlank()) TextButton(onClick = { reset() }) { Text(stringResource(R.string.lib_reset), color = U.c.accent, style = UType.Button) }
                            Text(
                                if (browse.filters > 0 || query.isNotBlank()) stringResource(R.string.lib_of, list.size, all.size) else books(list.size),
                                style = UType.Small.copy(color = U.c.muted), maxLines = 1,
                            )
                        }
                    }
                    if (oneOwn != null) Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.genre_line, oneOwn.name), style = UType.Small.copy(color = Color(oneOwn.argb)), modifier = Modifier.weight(1f))
                        TextButton(onClick = { changingGenre = oneOwn }) { Text(stringResource(R.string.genre_change_short), color = U.c.accent, style = UType.Button) }
                        TextButton(onClick = { removingGenre = oneOwn }) { Text(stringResource(R.string.delete), color = U.c.muted, style = UType.Button) }
                    }
                    if (view == CYCLES && cycles.isEmpty()) Text(stringResource(if (query.isBlank()) R.string.cycles_empty else R.string.lib_nothing), style = UType.Sub, modifier = Modifier.padding(top = 24.dp))
                    if (own != null && all.isEmpty()) Text(stringResource(R.string.shelf_own_empty), style = UType.Sub, modifier = Modifier.padding(top = 16.dp))
                    if (all.isEmpty() && own == null && view != CYCLES) Text(
                        stringResource(when (shelf) { Shelf.READING -> R.string.empty_reading; Shelf.WANT -> R.string.empty_want; Shelf.DONE -> R.string.empty_done; Shelf.ABANDONED -> R.string.empty_abandoned; else -> R.string.empty_all }),
                        style = UType.Sub, modifier = Modifier.padding(top = 24.dp),
                    )
                    if (shelf == Shelf.ABANDONED && all.isNotEmpty()) Text(stringResource(R.string.graveyard), style = UType.Sub.copy(fontStyle = FontStyle.Italic), modifier = Modifier.padding(top = 8.dp))
                    if (all.isNotEmpty() && list.isEmpty()) Text(stringResource(R.string.lib_nothing), style = UType.Sub, modifier = Modifier.padding(top = 24.dp))
                }
            }
            if (view == CYCLES) items(cycles, key = { it.key }, span = { GridItemSpan(3) }) { c ->
                if (spineMode) CycleShelf(c, shelfWidth, zoom, { go.series(c.name) }, { holding = it.id },
                    PlankLook.of(tabSettings.shelfWood, tabSettings.shelfTrim, tabSettings.shelfWall, tabSettings.shelfTexture).let { l ->
                        PlankLook(l.wood, l.trim, l.wall, l.texture, alignment = tabSettings.shelfOptions["align"] ?: "auto")
                    }) { go.book(it.id) }
                else CycleCard(c) { go.series(c.name) }
            }
            else if (spineMode) {
                // Until a book has been turned or laid down, a word on how.
                if (list.isNotEmpty() && decor.isEmpty() && data.books.none { it.pose.isNotEmpty() || it.spine.isNotEmpty() || it.place != 0 }) item(span = { GridItemSpan(3) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.pose_hint), style = UType.Muted, modifier = Modifier.weight(1f))
                        TextButton(onClick = { openStudio() }) { Text(stringResource(R.string.shelf_decorate), color = U.c.accent) }
                    }
                }
                // By number, not by the first book: the list keeps the item it shows first in place by its key, and carrying
                // that book off to another row took the whole shelf along (#160).
                itemsIndexed(planks, key = { i, _ -> "plank:$i" }, span = { _, _ -> GridItemSpan(3) }) { i, row ->
                    // The wall runs out to the screen's edges, past the list's side padding, with no white strips.
                    val bleed = with(androidx.compose.ui.platform.LocalDensity.current) { 18.dp.roundToPx() }
                    Column {
                        if (wallpaper && (i == 0 || looks[i - 1].wall.isEmpty())) Spacer(Modifier.height(16.dp))
                        ShelfZoom(zoom) {
                            val key = row.first().key
                            val objects = floating[key].orEmpty()
                            Box(if (i == planks.lastIndex) Modifier.onSizeChanged { lastRowHeight = it.height } else Modifier) {
                            Plank(
                                row, { go.book(it.id) }, { holding = it.id },
                                look = looks[i], onThing = { openStudio(it.id) },
                                floating = objects,
                                holdToMove = true,
                                bleed = bleed,
                            )
                            }
                        }
                    }
                }
                if (wallTail) item(span = { GridItemSpan(3) }, key = "wall:tail") {
                    // Down to the screen's bottom when the shelf is short; at least the room the + button needs.
                    val density = androidx.compose.ui.platform.LocalDensity.current
                    val least = with(density) { 96.dp.roundToPx() }
                    val fill by remember {
                        androidx.compose.runtime.derivedStateOf {
                            val info = grid.layoutInfo
                            val me = info.visibleItemsInfo.firstOrNull { it.key == "wall:tail" }
                            if (me == null) least else maxOf(least, info.viewportEndOffset - me.offset.y)
                        }
                    }
                    // Sized outside the zoom: inside it a dp is the shelf's own, larger or smaller.
                    Box(Modifier.fillMaxWidth().height(with(density) { fill.toDp() }).bleed(with(density) { 18.dp.roundToPx() })) {
                        ShelfZoom(zoom) { ShelfWallTail(looks.last(), lastRowHeight, Modifier.fillMaxSize()) }
                    }
                }
            }
            else if (listMode) items(list, key = { it.id }, span = { GridItemSpan(3) }) { b ->
                BookRow(b, view == ALL, b.id in picked, onLong = { pick(b.id) }) { if (picked.isNotEmpty()) pick(b.id) else go.book(b.id) }
            }
            else items(list, key = { it.id }) { b ->
                // Room at the foot: the cell is clipped, and a letter's tail (Д, у, р) hangs below its line.
                Column(Modifier.clip(RoundedCornerShape(8.dp)).combinedClickable(onLongClick = { pick(b.id) }) { if (picked.isNotEmpty()) pick(b.id) else go.book(b.id) }
                    .padding(bottom = 6.dp)) {
                    Box {
                        if (b.id in picked) Box(
                            Modifier.align(Alignment.TopStart).padding(5.dp).size(24.dp).clip(CircleShape).background(U.c.accent).zIndex(1f),
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Rounded.Check, null, tint = U.c.onAccent, modifier = Modifier.size(16.dp)) }
                        // An abandoned book fades like an old gravestone, its epitaph the reader's reason.
                        BookCover(b, Modifier.fillMaxWidth().aspectRatio(0.68f).graphicsLayer { alpha = if (b.shelfOf == Shelf.ABANDONED) FADED else 1f })
                        if (b.audio) Box(
                            Modifier.align(Alignment.TopEnd).padding(5.dp).size(22.dp).clip(CircleShape).background(U.c.bg.copy(alpha = 0.85f)),
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Rounded.Headphones, stringResource(R.string.f_audio), tint = U.c.ink, modifier = Modifier.size(13.dp)) }
                    }
                    Spacer(Modifier.height(6.dp))
                    // Under the cover only what the book has: the grid makes a row as tall as its tallest, so the covers
                    // of a row stand level and alike, and a row of short titles stays short.
                    val small = UType.Small
                    Column {
                        Text(b.title, style = small.copy(color = U.c.ink, fontWeight = FontWeight.SemiBold), maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (b.author.isNotBlank()) Text(b.author, style = small.copy(color = U.c.muted), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (b.shelfOf == Shelf.ABANDONED && b.note.isNotBlank()) Text(b.note, style = UType.Small.copy(fontStyle = FontStyle.Italic), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (b.shelfOf == Shelf.READING || b.shelfOf == Shelf.PAUSED || b.shelfOf == Shelf.DONE && b.rating != null) Column(
                        Modifier.padding(top = 4.dp), verticalArrangement = Arrangement.Center,
                    ) {
                        if (b.shelfOf == Shelf.READING || b.shelfOf == Shelf.PAUSED) {
                            val paused = b.shelfOf == Shelf.PAUSED
                            if (b.pages > 0) Row(verticalAlignment = Alignment.CenterVertically) {
                                Bar(b.fraction, Modifier.weight(1f).height(5.dp), color = if (paused) U.c.faint else U.c.accent, track = U.c.accentSoft)
                                Text("${Book.percentOf(b.pages, b.page)}%", style = UType.Small.copy(color = U.c.muted), modifier = Modifier.padding(start = 6.dp))
                            }
                            if (paused) Text(shelfName(Shelf.PAUSED), style = UType.Small.copy(color = U.c.muted))
                        }
                        if (b.shelfOf == Shelf.DONE && b.rating != null) Text(app.familiar.ui.components.starsText(b.rating), style = UType.Small.copy(color = U.c.gold))
                    }
                }
            }
        }
        if (picked.isNotEmpty()) Row(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(16.dp).clip(RoundedCornerShape(16.dp)).background(U.c.ink).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.picked_n, picked.size), style = UType.Strong.copy(color = U.c.bg), modifier = Modifier.weight(1f))
            TextButton(onClick = { shelving = true }) { Text(stringResource(R.string.picked_to_shelf), color = U.c.gold, style = UType.Button) }
            IconButton(onClick = { picked.clear() }) { Icon(Icons.Rounded.Close, stringResource(R.string.cancel), tint = U.c.bg) }
        }
        else FloatingActionButton(
            // On one of your own shelves the book is most likely in the library already (#124).
            onClick = { if (view.startsWith(OWN)) fromLib = true else go.editBook(on = view) },
            containerColor = U.c.accent,
            contentColor = U.c.onAccent,
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
        ) { Icon(Icons.Rounded.Add, stringResource(R.string.book_add)) }
    }
    }
    holding?.let { id -> data.books.firstOrNull { it.id == id }?.let { b -> BookLookSheet(b, data.books) { holding = null } } }
    if (fromLib) FromLibrarySheet(data, view.removePrefix(OWN), { fromLib = false }) { fromLib = false; go.editBook(on = view) }
    if (shelving) PickedShelvesSheet(data, picked.toList(), { shelving = false }) { picked.clear(); shelving = false }
    val tabName = when {
        view == ALL -> stringResource(R.string.lib_all)
        view == CYCLES -> stringResource(R.string.cycles)
        view.startsWith(OWN) -> view.removePrefix(OWN)
        view == Shelf.WANT.name -> stringResource(R.string.shelf_want_tab)
        else -> runCatching { Shelf.valueOf(view) }.getOrNull()?.let { shelfName(it) } ?: view
    }
    if (studio && planks.isNotEmpty()) ShelfStudio(tabSettings, planks, floating, looks, room + 12, data.owned, selected, { selected = it }, showRows, studioRow, view, tabName) {
        studio = false
    }
    if (filtering) FilterSheet(
        data, all, browse,
        onChange = { b -> genreKeys = b.genres.joinToString("\n"); format = b.format; stars = b.stars; cycle = b.series; author = b.author },
        onDismiss = { filtering = false },
    )
    if (adding) ShelfNameDialog(onDismiss = { adding = false }) { n ->
        container.scope.launch { Shelves.add(container, n) }
        view = OWN + n
    }
    renaming?.let { r -> ShelfNameDialog(r, onDismiss = { renaming = null }) { n -> container.scope.launch { Shelves.rename(container, r, n) }; view = OWN + n } }
    removing?.let { r ->
        app.familiar.ui.components.ConfirmDialog(
            title = stringResource(R.string.shelf_delete_title, r),
            text = stringResource(R.string.shelf_delete_text),
            confirm = stringResource(R.string.delete),
            danger = true,
            onConfirm = { container.scope.launch { Shelves.remove(container, r) }; view = Shelf.READING.name },
            onDismiss = { removing = null },
        )
    }
    changingGenre?.let { g ->
        GenreDialog(g.parent, g, data.genres, onDismiss = { changingGenre = null }) { to ->
            container.scope.launch { OwnGenres.change(container, g, to) }
            genreKeys = Browse.genreKey(to)
        }
    }
    removingGenre?.let { g -> RemoveGenreDialog(g, data.books, { removingGenre = null }) { genreKeys = "" } }
}

internal const val OWN = "own:"
private const val CYCLES = "cycles"
private const val ALL = "all"

/** How the shelf is shown. */
private enum class View { COVERS, LIST, SPINES }

/** Covers, a list or spines on planks: the icon shows the one on, the menu offers all three. */
@Composable
private fun ViewMenu(current: View, studio: (() -> Unit)?, onPick: (View) -> Unit) {
    var open by remember { mutableStateOf(false) }
    fun icon(v: View) = when (v) { View.COVERS -> Icons.Rounded.GridView; View.LIST -> Icons.Rounded.ViewList; View.SPINES -> Icons.Rounded.ViewWeek }
    @Composable fun name(v: View) = stringResource(when (v) { View.COVERS -> R.string.lib_as_covers; View.LIST -> R.string.lib_as_list; View.SPINES -> R.string.lib_as_spines })
    Box {
        IconButton(onClick = { open = true }) { Icon(icon(current), stringResource(R.string.lib_view), tint = U.c.muted) }
        DropdownMenu(open, { open = false }, containerColor = U.c.bg) {
            View.entries.forEach { v ->
                val on = v == current
                DropdownMenuItem(
                    text = { Text(name(v), style = if (on) UType.Strong.copy(color = U.c.accent) else UType.Body) },
                    leadingIcon = { Icon(icon(v), null, tint = if (on) U.c.accent else U.c.muted) },
                    onClick = { onPick(v); open = false },
                )
            }
            if (studio != null) DropdownMenuItem(
                text = { Text(stringResource(R.string.studio_title), style = UType.Strong.copy(color = U.c.accent)) },
                leadingIcon = { Icon(Icons.Rounded.LocalFlorist, null, tint = U.c.accent) },
                onClick = { open = false; studio() },
            )
        }
    }
}

/** The reader's own shelf, to rename or delete: a tool in the row with the order and filters, its menu behind it. */
@Composable
private fun OwnShelfMenu(onRename: () -> Unit, onDelete: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        ToolButton(Icons.Rounded.Edit, stringResource(R.string.shelf_menu), false) { open = true }
        DropdownMenu(open, { open = false }, containerColor = U.c.bg) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.shelf_rename), style = UType.Body) },
                leadingIcon = { Icon(Icons.Rounded.Edit, null, tint = U.c.muted) },
                onClick = { open = false; onRename() },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.shelf_delete_item), style = UType.Body.copy(color = U.c.danger)) },
                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = U.c.danger) },
                onClick = { open = false; onDelete() },
            )
        }
    }
}

/** The order of the shelf; picking the same one again turns it round. */
@Composable
private fun SortChip(browse: Browse, onSort: (Browse) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        ToolButton(Icons.AutoMirrored.Rounded.Sort, sortName(browse.sort) + if (browse.reverse) " ↑" else "", false) { open = true }
        DropdownMenu(open, { open = false }, containerColor = U.c.bg) {
            Sort.entries.forEach { s ->
                val on = s == browse.sort
                DropdownMenuItem(
                    text = { Text((if (on) (if (browse.reverse) "↑ " else "↓ ") else "    ") + sortName(s), style = if (on) UType.Strong.copy(color = U.c.accent) else UType.Body) },
                    onClick = { onSort(if (on) browse.copy(reverse = !browse.reverse) else browse.copy(sort = s, reverse = false)); open = false },
                )
            }
        }
    }
}

/** A shelf to open: its name, underlined in [color] while it's the one shown. */
@Composable
private fun ShelfTabLabel(text: String, selected: Boolean, color: Color = U.c.accent, count: Int? = null, onClick: () -> Unit) {
    Column(
        Modifier.width(IntrinsicSize.Max).clip(RoundedCornerShape(6.dp)).clickable(onClick = onClick).padding(top = 8.dp)
            .semantics { this.selected = selected; role = Role.Tab },
    ) {
        Row(Modifier.padding(horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(text, maxLines = 1, style = if (selected) UType.Strong.copy(color = color) else UType.Body.copy(color = if (color == U.c.accent) U.c.muted else color.copy(alpha = 0.8f)))
            if (count != null && count > 0) Text(
                count.toString(), maxLines = 1,
                style = UType.Small.copy(color = if (selected) color else U.c.faint, fontWeight = FontWeight.SemiBold),
                modifier = Modifier.padding(start = 5.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)).background(if (selected) color else Color.Transparent))
    }
}

/** How the shelf is shown (order, filters): a small icon button, tinted while something is on. */
@Composable
private fun ToolButton(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, on: Boolean, color: Color? = null, onClick: () -> Unit) {
    val tint = color ?: if (on) U.c.accent else U.c.muted
    Row(
        Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, style = UType.Small.copy(color = tint, fontWeight = FontWeight.SemiBold), maxLines = 1)
    }
}

@Composable
private fun sortName(s: Sort): String = stringResource(
    when (s) {
        Sort.RECENT -> R.string.sort_recent
        Sort.ADDED -> R.string.sort_added
        Sort.TITLE -> R.string.sort_title
        Sort.AUTHOR -> R.string.sort_author
        Sort.RATING -> R.string.sort_rating
        Sort.PROGRESS -> R.string.sort_progress
        Sort.LENGTH -> R.string.sort_length
        Sort.SERIES -> R.string.sort_series
        Sort.MANUAL -> R.string.sort_manual
    }
)

/** A book as a line: a small cover, the title, author, genre and how far along. */
@Composable
private fun BookRow(b: Book, withShelf: Boolean, picked: Boolean = false, onLong: () -> Unit = {}, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(if (picked) U.c.accentSoft else Color.Transparent).combinedClickable(onLongClick = onLong, onClick = onClick), verticalAlignment = Alignment.CenterVertically) {
        if (picked) Icon(Icons.Rounded.CheckCircle, null, tint = U.c.accent, modifier = Modifier.padding(end = 8.dp).size(22.dp))
        BookCover(b, Modifier.width(46.dp).height(66.dp).graphicsLayer { alpha = if (b.shelfOf == Shelf.ABANDONED) FADED else 1f }, small = true)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(b.title, style = UType.Strong, maxLines = 2)
            if (b.author.isNotBlank()) Text(b.author, style = UType.Muted, maxLines = 1)
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (b.audio) Icon(Icons.Rounded.Headphones, null, tint = U.c.faint, modifier = Modifier.padding(end = 4.dp).height(13.dp).width(13.dp))
                Text(bookGenre(b) + if (withShelf) " · " + shelfName(b.shelfOf) else "", style = UType.Small.copy(color = bookColor(b)), maxLines = 1)
            }
            when {
                b.shelfOf == Shelf.DONE -> if (b.rating != null) Text(app.familiar.ui.components.starsText(b.rating), style = UType.Small.copy(color = U.c.gold))
                b.shelfOf == Shelf.ABANDONED -> if (b.note.isNotBlank()) Text("«" + b.note + "»", style = UType.Small.copy(fontStyle = FontStyle.Italic), maxLines = 2, modifier = Modifier.padding(top = 2.dp))
                b.shelfOf == Shelf.READING || b.shelfOf == Shelf.PAUSED -> {
                    if (b.pages > 0) Bar(b.fraction, Modifier.padding(top = 4.dp).height(4.dp), color = if (b.shelfOf == Shelf.PAUSED) U.c.faint else U.c.accent, track = U.c.accentSoft)
                    Text(progressLabel(b) + if (b.shelfOf == Shelf.PAUSED) " · " + shelfName(Shelf.PAUSED) else "", style = UType.Small, modifier = Modifier.padding(top = 2.dp))
                }
                else -> {}
            }
        }
    }
}

/** The authors on this shelf (#156), one at a time: the commonest at hand, the rest by name behind a search. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AuthorFilter(shown: List<Book>, browse: Browse, onChange: (Browse) -> Unit) {
    val authors = remember(shown) { Browse.authorsOf(shown) }
    if (authors.isEmpty() && browse.author.isBlank()) return
    var whole by rememberSaveable { mutableStateOf(false) }
    var part by rememberSaveable { mutableStateOf("") }
    SectionTitle(stringResource(R.string.f_author))
    val many = authors.size > AUTHORS_AT_HAND
    if (whole && many) UTextField(part, { part = it.replace("\n", "").take(40) }, Modifier.padding(bottom = 8.dp), placeholder = stringResource(R.string.lib_author_hint))
    val words = part.trim().lowercase()
    val found = if (whole && many) authors.entries.filter { words in it.key.lowercase() }.sortedWith(compareBy(java.text.Collator.getInstance(java.util.Locale.getDefault())) { Browse.surname(it.key) })
        else authors.entries.sortedByDescending { it.value }.take(AUTHORS_AT_HAND)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (browse.author.isNotBlank() && found.take(AUTHORS_FOUND).none { it.key.equals(browse.author, true) }) Chip(browse.author.take(32), true, { onChange(browse.copy(author = "")) }, U.c.gold)
        found.take(AUTHORS_FOUND).forEach { (name, n) ->
            val on = name.equals(browse.author, true)
            Chip(name.take(32) + " · $n", on, { onChange(browse.copy(author = if (on) "" else name)) }, U.c.gold)
        }
        if (many && !whole) Chip(stringResource(R.string.lib_authors_all, authors.size), false, { whole = true }, U.c.accent)
    }
    if (whole && found.isEmpty()) Text(stringResource(R.string.lib_nothing), style = UType.Muted)
    if (whole && found.size > AUTHORS_FOUND) Text(stringResource(R.string.lib_authors_more, found.size - AUTHORS_FOUND), style = UType.Muted, modifier = Modifier.padding(top = 6.dp))
}

private const val AUTHORS_AT_HAND = 8
private const val AUTHORS_FOUND = 40

/** Genres, paper or audio, and stars: what the shelf is narrowed to. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun FilterSheet(data: FamiliarData, shown: List<Book>, browse: Browse, onChange: (Browse) -> Unit, onDismiss: () -> Unit) {
    val container = androidx.compose.ui.platform.LocalContext.current.container
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    // The sheet animates shut on the screen's own scope: the app's background one has no frame clock.
    val ui = androidx.compose.runtime.rememberCoroutineScope()
    var adding by remember { mutableStateOf(false) }
    var managing by remember { mutableStateOf(false) }
    if (managing) OwnGenresSheet(data.genres, data.books, onDismiss = { managing = false }) { from, to ->
        val k = Browse.genreKey(from)
        if (k in browse.genres) onChange(browse.copy(genres = browse.genres - k + listOfNotNull(to?.let { Browse.genreKey(it) })))
    }
    val names = Genre.entries.associateWith { genreName(it) }
    fun toggle(k: String) = onChange(browse.copy(genres = if (k in browse.genres) browse.genres - k else browse.genres + k))
    // Only the genres there are books in, so the sheet stays short; anything picked stays too.
    val present = shown.map { Genre.of(it.genre) }.toSet()
    val ownPresent = shown.mapNotNull { OwnGenre.of(it)?.key }.toSet()
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, containerColor = U.c.bg) {
        // The filters scroll; the buttons stay at the bottom. A fixed height: a sheet sized by what it holds
        // measures itself again as it's dragged, and jumps against the scroll inside.
        Column(Modifier.fillMaxHeight(SHEET_HEIGHT).padding(horizontal = 18.dp).navigationBarsPadding().padding(bottom = 12.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            // The title says at once how many books are left, so the reader sees what each tap does.
            Row(verticalAlignment = Alignment.Bottom) {
                Text(stringResource(R.string.lib_filter), style = UType.Title, modifier = Modifier.weight(1f))
                Text(stringResource(R.string.lib_of, shown.count { b -> browse.matches(b, names) }, shown.size), style = UType.Small.copy(color = U.c.muted))
            }
            // Genres as spines on a shelf: a stripe of the genre's colour, its own genres right after (#139 review).
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionTitle(stringResource(R.string.f_genre), Modifier.weight(1f))
                TextButton(onClick = { adding = true }) { Text("+ " + stringResource(R.string.genre_own), color = U.c.gold, style = UType.Small) }
                if (data.genres.isNotEmpty()) TextButton(onClick = { managing = true }) { Text("✎", color = U.c.gold, style = UType.Small) }
            }
            val owns = data.genres.filter { it.key in ownPresent || Browse.genreKey(it) in browse.genres }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Genre.entries.filter { it in present || Browse.genreKey(it) in browse.genres }.forEach { g ->
                    Spine(genreName(g), genreColor(g), Browse.genreKey(g) in browse.genres) { toggle(Browse.genreKey(g)) }
                }
                owns.forEach { o -> Spine(o.name, Color(o.argb), Browse.genreKey(o) in browse.genres, own = true) { toggle(Browse.genreKey(o)) } }
            }
            // The cycles on this shelf, one at a time: picking one shows its volumes in order.
            val cycles = remember(shown) { Series.all(shown).map { it.name }.sortedWith(java.text.Collator.getInstance(java.util.Locale.getDefault()).apply { strength = java.text.Collator.PRIMARY }) }
            if (cycles.isNotEmpty() || browse.series.isNotBlank()) {
                SectionTitle(stringResource(R.string.lib_cycle))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    (cycles + listOfNotNull(browse.series.takeIf { it.isNotBlank() && cycles.none { c -> c.equals(it, true) } })).forEach { c ->
                        val on = c.equals(browse.series, true)
                        Chip(c.take(28), on, { onChange(browse.copy(series = if (on) "" else c)) }, U.c.gold)
                    }
                }
            }
            AuthorFilter(shown, browse, onChange)
            SectionTitle(stringResource(R.string.lib_format))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    Triple(Format.ANY, R.string.lib_any, Icons.Rounded.AllInclusive),
                    Triple(Format.PAPER, R.string.lib_paper, Icons.AutoMirrored.Rounded.MenuBook),
                    Triple(Format.EBOOK, R.string.lib_ebook, Icons.Rounded.TabletAndroid),
                    Triple(Format.AUDIO, R.string.lib_audio, Icons.Rounded.Headphones),
                ).forEach { (f, res, icon) ->
                    FormatTile(stringResource(res), icon, browse.format == f, Modifier.weight(1f)) { onChange(browse.copy(format = f)) }
                }
            }
            SectionTitle(stringResource(R.string.your_rating))
            app.familiar.ui.components.Segmented(listOf(0, 3, 4, 5), browse.stars, { n -> if (n == 0) stringResource(R.string.lib_any) else "★".repeat(n) + if (n < 5) "+" else "" }, { n -> onChange(browse.copy(stars = n)) })
        }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { onChange(browse.copy(genres = emptySet(), format = Format.ANY, stars = 0, series = "", author = "")) }) { Text(stringResource(R.string.lib_reset), color = U.c.muted, style = UType.Button) }
                Spacer(Modifier.weight(1f))
                PrimaryButton(stringResource(R.string.lib_show, books(shown.count { b -> browse.matches(b, names) })), {
                    ui.launch { sheet.hide() }.invokeOnCompletion { onDismiss() }
                })
            }
        }
    }
    if (adding) GenreDialog(Genre.OTHER, taken = data.genres, onDismiss = { adding = false }) { g ->
        container.scope.launch { OwnGenres.add(container, g) }
    }
}

/** A genre in the filter, drawn as a book's spine: a band of its colour down the left, filled in its colour once picked. */
@Composable
private fun Spine(name: String, color: Color, on: Boolean, own: Boolean = false, onClick: () -> Unit) {
    Row(
        Modifier.height(36.dp).clip(U.RSm)
            .background(if (on) color.copy(alpha = 0.22f) else U.c.surface)
            .border(1.dp, if (on) color.copy(alpha = 0.7f) else U.c.line, U.RSm)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(7.dp).fillMaxHeight().background(color))
        // An own genre wears a second, thin band: a subgenre tucked under its genre.
        if (own) Box(Modifier.padding(start = 2.dp).width(2.dp).fillMaxHeight().background(color.copy(alpha = 0.6f)))
        Text(name, style = UType.Small.copy(color = if (on) U.c.ink else U.c.muted, fontWeight = if (on) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Medium),
            maxLines = 1, modifier = Modifier.padding(start = 9.dp, end = 12.dp))
    }
}

/** A format in the filter: its glyph over its name, one of four side by side. */
@Composable
private fun FormatTile(name: String, icon: androidx.compose.ui.graphics.vector.ImageVector, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.clip(U.RSm).background(if (on) U.c.accentSoft else U.c.surface)
            .border(1.dp, if (on) U.c.accent.copy(alpha = 0.6f) else U.c.line, U.RSm)
            .clickable(onClick = onClick).padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        androidx.compose.material3.Icon(icon, null, tint = if (on) U.c.accent else U.c.muted, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(4.dp))
        Text(name, style = UType.Small.copy(color = if (on) U.c.accent else U.c.muted, fontSize = 12.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** A cycle: its covers fanned out, and how many volumes are read. */
@Composable
fun CycleCard(c: Series, onClick: () -> Unit) {
    app.familiar.ui.components.UCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy((-22).dp)) {
                c.books.take(4).forEach { b ->
                    BookCover(b, Modifier.width(46.dp).height(66.dp), small = true)
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(c.name, style = UType.Strong, maxLines = 2)
                Text(stringResource(R.string.cycle_of, c.done, c.books.size), style = UType.Muted.copy(color = if (c.complete) U.c.gold else U.c.muted))
                c.next?.takeIf { c.done > 0 }?.let { n -> Text(stringResource(R.string.cycle_next, n.title), style = UType.Small.copy(color = U.c.accent), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                Spacer(Modifier.height(6.dp))
                Bar(c.done / c.books.size.toFloat(), Modifier.height(5.dp), color = U.c.gold, track = U.c.goldSoft)
            }
        }
    }
}

/** How much of an abandoned book's cover still shows. */
private const val FADED = 0.45f

/** How much of the screen the filter sheet takes, whatever is in it. */
private const val SHEET_HEIGHT = 0.85f

/**
 * The reader's own shelves for the books [ids] picked together (#74): a shelf ticked holds every one of them;
 * ticking puts them all on it, unticking takes them all off. [onDone] once it's applied.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PickedShelvesSheet(data: FamiliarData, ids: List<Long>, onDismiss: () -> Unit, onDone: () -> Unit) {
    val container = androidx.compose.ui.platform.LocalContext.current.container
    val books = data.books.filter { it.id in ids }
    val common = remember(ids) { books.map { it.tagList.toSet() }.reduceOrNull { a, b -> a intersect b } ?: emptySet() }
    var chosen by remember(ids) { mutableStateOf(common) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = U.c.bg) {
        Column(Modifier.padding(horizontal = 18.dp).navigationBarsPadding().padding(bottom = 24.dp)) {
            Text(stringResource(R.string.picked_shelves_title, books.size), style = UType.Title)
            Text(stringResource(R.string.picked_shelves_text), style = UType.Muted, modifier = Modifier.padding(top = 4.dp, bottom = 12.dp))
            ShelfChips(data.shelves, chosen) { chosen = it }
            Spacer(Modifier.height(18.dp))
            app.familiar.ui.components.PrimaryButton(stringResource(R.string.save), {
                val add = chosen - common
                val drop = common - chosen
                container.write { books.forEach { b -> dao().updateBook(b.copy(tags = ((b.tagList.toSet() + add) - drop).joinToString("\n"))) } }
                onDone()
            }, Modifier.fillMaxWidth())
        }
    }
}

/** Put a book you already have on one of your own shelves (#124): find it and tap; or write down a new one. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FromLibrarySheet(data: FamiliarData, shelf: String, onDismiss: () -> Unit, onNew: () -> Unit) {
    val container = androidx.compose.ui.platform.LocalContext.current.container
    var q by remember { mutableStateOf("") }
    val off = data.books.filter { shelf !in it.tagList }
    val found = off.filter { q.isBlank() || it.title.contains(q.trim(), true) || it.author.contains(q.trim(), true) }
        .sortedByDescending { it.finished ?: it.started ?: it.added }.take(60)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = U.c.bg) {
        Column(Modifier.padding(horizontal = 18.dp).navigationBarsPadding().padding(bottom = 16.dp)) {
            Text(stringResource(R.string.shelf_add_title, shelf), style = UType.Title)
            app.familiar.ui.components.SoftButton(stringResource(R.string.shelf_add_new), onNew, Modifier.fillMaxWidth().padding(top = 12.dp), icon = Icons.Rounded.Add)
            if (off.isNotEmpty()) {
                app.familiar.ui.components.SectionTitle(stringResource(R.string.shelf_add_have))
                app.familiar.ui.components.UTextField(q, { q = it }, Modifier.fillMaxWidth(), placeholder = stringResource(R.string.shelf_add_search))
                androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxWidth().height(380.dp).padding(top = 8.dp)) {
                    items(found, key = { it.id }) { b ->
                        Column(Modifier.fillMaxWidth().clip(U.RMd).clickable {
                            container.write { dao().updateBook(b.copy(tags = (b.tagList + shelf).joinToString("\n"))) }
                        }.padding(vertical = 10.dp, horizontal = 4.dp)) {
                            Text(b.title, style = UType.Strong, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                            if (b.author.isNotBlank()) Text(b.author, style = UType.Small, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
