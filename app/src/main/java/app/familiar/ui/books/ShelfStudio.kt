package app.familiar.ui.books

import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Forest
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.foundation.shape.CircleShape
import kotlinx.coroutines.delay
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyColumn
import app.familiar.ui.books
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.animation.core.animateDpAsState
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.ViewWeek
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.familiar.R
import app.familiar.container
import app.familiar.data.Covers
import app.familiar.data.Settings
import app.familiar.domain.Trinket
import app.familiar.ui.components.*
import app.familiar.ui.theme.U
import app.familiar.ui.theme.UType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private typealias ChangeShelf = ((Settings) -> Settings) -> Unit
private enum class Upload { OBJECT, WALL, WOOD }

@Composable
internal fun ShelfStudio(
    settings: Settings, rows: List<List<Spines.Group>>, floating: Map<String, List<Decor.Placed>>,
    looks: List<PlankLook>, width: Int, finds: Set<Trinket>, selected: Long?, select: (Long?) -> Unit, showRows: Boolean, startRow: Int,
    /** The tab of the shelf the studio was opened on, and its name: a look of its own is that tab's. */
    shelfTab: String, tabName: String, close: () -> Unit,
) {
    val context = LocalContext.current
    val app = context.container
    val scope = rememberCoroutineScope()
    val history = remember { ShelfHistory() }
    val update: ChangeShelf = { change ->
        app.scope.launch(Dispatchers.Main.immediate) { app.settings.update { history.edit(it) { s -> s.editTab(shelfTab, change) } } }
    }
    val start = rememberSaveable { ShelfDesign(settings).save("original") }
    // On the cycles' tab there are no rows or figurines of the reader's making: only the look and the styles.
    val limited = shelfTab == "cycles"
    var tab by rememberSaveable { mutableIntStateOf(if (limited) 2 else if (showRows) 1 else 0) }
    // The preview always shows the rows around the chosen one, which is framed and chosen with a tap; what a change
    // applies to is said where the change is made (StyleControls), not by one switch over everything.
    val allRows = true
    var page by rememberSaveable { mutableIntStateOf(startRow) }
    val placed = remember(settings.shelfDecor) { Decor.parse(settings.shelfDecor) }
    val current = floating.values.firstNotNullOfOrNull { items -> items.firstOrNull { it.id == selected } }
        ?: placed.firstOrNull { it.id == selected }
    val index = if (current == null) -1 else rows.indexOfFirst { row ->
        floating[row.first().key]?.contains(current) == true || row.any { g -> g.pieces.any { it.ornament == current } }
    }
    val at = if (index >= 0) index else page.coerceIn(rows.indices)
    val row = rows[at]
    // Bulk changes always use the whole collection. Only the image is paged when the
    // entire collection would exceed a phone's safe bitmap size.
    val capacity = cardCapacity(rows, settings.shelfZoom)
    val first = if (allRows) at / capacity * capacity else at
    val end = if (allRows) minOf(first + capacity, rows.size) else first + 1
    val visible = rows.subList(first, end)
    fun target(i: Int) { page = i; select(null) }
    val anchor = ShelfMove.anchor(row)
    fun choose(o: Decor.Placed?) {
        page = at
        tab = 0
        select(o?.id)
    }
    var rejected by remember { mutableIntStateOf(0) }
    fun put(o: Decor.Placed, adding: Boolean = false) {
        val fitted = if (!o.free || o.key.isEmpty()) o else {
            // A drag may have started on a different row before the selection recomposed.
            val destination = if (adding) row else rows.firstOrNull { r ->
                floating[r.first().key]?.any { it.id == o.id } == true
            } ?: row
            ShelfSpace(destination, maxOf(width, Spines.span(destination)), settings.shelfAlignment(destination.first().key)).let { space ->
                val others = floating[destination.first().key].orEmpty()
                // A new one is made smaller when there's no room for it whole, rather than not put up at all.
                space.place(o, others, adding) ?: if (!adding) null else (90 downTo 50 step 10)
                    .firstNotNullOfOrNull { space.place(o.copy(scale = it), others, adding = true) }
            }
        }
        if (fitted == null) {
            rejected++
            Toast.makeText(context, R.string.studio_full, Toast.LENGTH_SHORT).show()
            return
        }
        // A crowded row shows an object smaller, or in a temporary grid, without changing it (ShelfSpace.arrange).
        // Only what the user touched is saved: a drag keeps the stored size, a flip or turn the stored place too.
        val stored = placed.firstOrNull { it.id == fitted.id }
        val shown = floating.values.firstNotNullOfOrNull { items -> items.firstOrNull { it.id == fitted.id } }
        var saved = fitted
        if (stored != null && shown != null && stored.free && fitted.free) {
            if (o.scale == shown.scale) saved = saved.copy(scale = stored.scale)
            if (o.x == shown.x && o.y == shown.y) saved = saved.copy(x = stored.x, y = stored.y)
        }
        // An emergency layout after reflow may draw below the allowed slider minimum.
        if (saved.scale < 40) saved = saved.copy(scale = stored?.scale ?: 40)
        update { s -> s.copy(shelfDecor = Decor.put(s.shelfDecor, saved, saved.key)) }
        choose(fitted.takeIf { it.key.isNotEmpty() })
    }
    // Shown over the preview until the first figurine has been moved or the hint closed.
    val dragHint = settings.shelfOptions["seen:drag"] == null && floating.values.any { it.isNotEmpty() }
    fun dragSeen() { if (dragHint) app.scope.launch { app.settings.update { it.copy(shelfOptions = it.shelfOptions + ("seen:drag" to "1")) } } }
    val drag = remember { ShelfDrag().apply { books = false } }
    drag.onThingHold = { choose(it) }
    drag.onFreeDrop = { o, key, left, base ->
        dragSeen()
        val to = ShelfMove.putThing(rows, floating, settings, width, o, key, left, base)
        if (to == null) {
            rejected++
            Toast.makeText(context, R.string.studio_full, Toast.LENGTH_SHORT).show()
        } else {
            update { s -> s.copy(shelfDecor = Decor.put(s.shelfDecor, to, to.key)) }
            choose(to)
            page = rows.indexOfFirst { it.first().key == key }.coerceAtLeast(0)
        }
    }
    fun add(key: String) {
        val existing = placed.firstOrNull { it.key == key }
        val onRow = floating[row.first().key].orEmpty()
        if (existing != null && (onRow.any { it.id == existing.id } || row.any { g -> g.pieces.any { it.ornament == existing } })) {
            choose(existing)
        } else {
            val item = existing ?: Decor.Placed(System.currentTimeMillis(), anchor, key)
            // Near the right of the screen: on a row longer than it, where the row starts, not at its far end.
            val span = Spines.span(row)
            put(item.copy(after = anchor, x = if (span > width) 940 * width / span else 940, y = 0), adding = true)
        }
    }
    // Whether the background and the books' place are being set for the chosen row alone: as it is now, at first.
    var wallRow by rememberSaveable(row.first().key) { mutableStateOf(settings.shelfOptions.containsKey("wall:" + row.first().key)) }
    var alignRow by rememberSaveable(row.first().key) { mutableStateOf(settings.shelfOptions.containsKey("align:" + row.first().key)) }
    val optionKey = if (wallRow) row.first().key else null
    var upload by rememberSaveable { mutableStateOf(Upload.OBJECT) }
    var busy by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch {
            busy = true
            val key = Covers.importShelfImage(context, uri)
            busy = false
            if (key == null) Toast.makeText(context, R.string.studio_error, Toast.LENGTH_SHORT).show()
            else {
                update { s ->
                    val saved = s.copy(shelfImages = s.shelfImages + key)
                    when (upload) {
                        Upload.WALL -> saved.withShelfOption("wall", optionKey, key)
                        Upload.WOOD -> saved.copy(shelfTexture = key)
                        Upload.OBJECT -> saved
                    }
                }
                if (upload == Upload.OBJECT) add(key)
            }
        }
    }
    fun pick(kind: Upload) { if (!busy) { upload = kind; picker.launch("image/*") } }
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        BoxWithConstraints(Modifier.fillMaxSize().background(U.c.bg).safeDrawingPadding().imePadding()) {
            val limit = maxHeight * 0.39f
            val compact = maxHeight < 520.dp
            var sharing by remember { mutableStateOf(false) }
            if (sharing) ShelfCardPreview(
                settings, rows, floating, first until end, capacity, maxWidth - 36.dp,
                dismiss = { sharing = false },
            )
            val look = looks[at]
            val galleryScroll = rememberScrollState()
            val controlsScroll = rememberScrollState()
            val scrolling = if (tab == 0 && current == null) galleryScroll else controlsScroll
            // Scrolling the controls folds the preview to the chosen row, to give them the room; pulling down at
            // their top, or another tab, opens it again. A latch, not the scroll offset: the room the fold gives
            // could end the scroll and unfold it again.
            var folded by remember { mutableStateOf(false) }
            LaunchedEffect(tab, selected) { controlsScroll.scrollTo(0); folded = false }
            LaunchedEffect(scrolling) { snapshotFlow { scrolling.value }.collect { if (it > 48) folded = true } }
            val unfold = remember {
                object : NestedScrollConnection {
                    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                        if (available.y > 6f && source == NestedScrollSource.UserInput) folded = false
                        return Offset.Zero
                    }
                }
            }
            var picking by remember { mutableStateOf(false) }
            if (picking) RowPicker(rows, at, { picking = false }) { target(it); picking = false }
            Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)
                .then(if (compact) Modifier.verticalScroll(scrolling) else Modifier)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BasicText(stringResource(R.string.studio_title), modifier = Modifier.weight(1f),
                        style = UType.Title, maxLines = 1, autoSize = TextAutoSize.StepBased(17.sp, 27.sp, 1.sp))
                    val canUndo = history.canUndo.value && !busy
                    IconButton(enabled = canUndo, onClick = {
                        target(at)
                        app.scope.launch(Dispatchers.Main.immediate) { app.settings.update(history::undo) }
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, stringResource(R.string.studio_step_back),
                            tint = if (canUndo) U.c.accent else U.c.faint)
                    }
                    IconButton(enabled = !busy, onClick = { sharing = true }) {
                        Icon(Icons.Rounded.Share, stringResource(R.string.studio_share), tint = U.c.accent)
                    }
                    TextButton(onClick = close) { Text(stringResource(R.string.done), style = UType.Button, color = U.c.accent) }
                }
                // The whole shelf scrolls in the preview, row by row, however many there are: only the rows on screen
                // are drawn. The chosen one is framed, and brought into view when it changes.
                val previewList = rememberLazyListState(initialFirstVisibleItemIndex = at)
                var chosenHeight by remember { mutableIntStateOf(0) }
                val accent = U.c.accent
                val density = androidx.compose.ui.platform.LocalDensity.current
                // Again whenever the preview's height changes (it folds and unfolds in steps): the first time smoothly.
                LaunchedEffect(at) {
                    var first = true
                    snapshotFlow { previewList.layoutInfo.viewportSize.height }.collect {
                        val info = previewList.layoutInfo
                        val seen = info.visibleItemsInfo.firstOrNull { it.index == at }
                        if (seen == null || seen.offset < info.viewportStartOffset || seen.offset + seen.size > info.viewportEndOffset) {
                            if (first) previewList.animateScrollToItem(at) else previewList.scrollToItem(at)
                        }
                        first = false
                    }
                }
                val rowHeight = if (chosenHeight > 0) with(density) { chosenHeight.toDp() } + 16.dp else null
                val shown by animateDpAsState(
                    if (compact) 290.dp else if (folded && rowHeight != null && rows.size > 1) minOf(rowHeight, limit) else limit,
                    label = "preview",
                )
                val span = remember { floatArrayOf(0f, 0f) }
                CarryScroll(drag, { span[0] to span[1] }) { previewList.scrollBy(it) }
                CompositionLocalProvider(LocalShelfDrag provides drag) {
                Carrying(drag, Modifier.fillMaxWidth(), settings.shelfZoom) {
                    LazyColumn(Modifier.fillMaxWidth().heightIn(max = shown)
                        .onGloballyPositioned { c -> c.boundsInRoot().let { r -> span[0] = r.top; span[1] = r.height } }, state = previewList,
                        contentPadding = PaddingValues(vertical = 8.dp)) {
                        items(rows.size, key = { it }) { position ->
                            val shelf = rows[position]
                            val on = position == at && rows.size > 1
                            val pickRow = { target(position) }
                            Column(Modifier.fillMaxWidth()) {
                                if (position > 0 && looks[position - 1].wall.isEmpty()) Spacer(Modifier.height(12.dp))
                                Box(Modifier.fillMaxWidth()
                                    .then(if (on) Modifier.onSizeChanged { chosenHeight = it.height } else Modifier)
                                    .drawWithContent {
                                        drawContent()
                                        if (on) drawRoundRect(accent, Offset(1.dp.toPx(), 1.dp.toPx()),
                                            Size(size.width - 2.dp.toPx(), size.height - 2.dp.toPx()),
                                            CornerRadius(8.dp.toPx()), style = Stroke(2.dp.toPx()))
                                    }
                                    .then(if (rows.size > 1) Modifier.semantics { this.selected = on }
                                        .clickable(onClickLabel = stringResource(R.string.studio_row, position + 1, rows.size), onClick = pickRow)
                                        else Modifier)) {
                                    ShelfZoom(settings.shelfZoom) {
                                        Plank(shelf, { pickRow() }, look = looks[position],
                                            floating = floating[shelf.first().key].orEmpty(),
                                            onThing = { choose(it) }, tall = true)
                                    }
                                }
                            }
                        }
                    }
                    if (dragHint && tab == 0) Row(
                        Modifier.align(Alignment.BottomCenter).padding(8.dp).clip(RoundedCornerShape(50))
                            .background(U.c.ink.copy(alpha = 0.82f)).padding(start = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(stringResource(R.string.studio_drag_hint), style = UType.Small.copy(color = U.c.bg))
                        IconButton(onClick = ::dragSeen, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Rounded.Close, stringResource(R.string.studio_drag_hint_close), tint = U.c.bg, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                }
                Spacer(Modifier.height(12.dp))
                StudioTabs(tab, if (limited) setOf(2, 3) else setOf(0, 1, 2, 3)) { tab = it }
                if (rows.size > 1 && tab != 3 && !limited) {
                    // The chosen row, framed in the preview: a tap there picks another, the arrows step.
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).clip(U.RSm).clickable(onClickLabel = stringResource(R.string.studio_rows_pick)) { picking = true }
                            .padding(vertical = 4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(stringResource(R.string.studio_row, at + 1, rows.size), style = UType.Strong)
                                Icon(Icons.Rounded.ExpandMore, null, tint = U.c.accent, modifier = Modifier.size(20.dp))
                            }
                            Text(stringResource(R.string.studio_row_tap), style = UType.Small.copy(color = U.c.muted))
                        }
                        IconButton(onClick = { target(at - 1) }, enabled = at > 0) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, stringResource(R.string.studio_previous), tint = if (at > 0) U.c.accent else U.c.faint)
                        }
                        IconButton(onClick = { target(at + 1) }, enabled = at < rows.size - 1) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, stringResource(R.string.studio_next), tint = if (at < rows.size - 1) U.c.accent else U.c.faint)
                        }
                    }
                }
                Column(Modifier.fillMaxWidth().then(if (compact) Modifier else Modifier.weight(1f).nestedScroll(unfold).verticalScroll(scrolling))
                    .padding(top = 8.dp, bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth(), color = U.c.accent)
                    when (tab) {
                        0 -> if (current == null) {
                            if (rows.size > 1) Text(stringResource(R.string.studio_adds_to, at + 1), style = UType.Muted)
                            Gallery(settings, placed, finds, ::add, { pick(Upload.OBJECT) })
                        } else key(current.id, rejected) { ObjectControls(current, { put(it) }) { choose(null) } }
                        1 -> RowControls(settings, rows, at, true, { change ->
                            target(at)
                            update(change)
                        }, { focus -> target(focus) })
                        2 -> {
                            // This tab's own look, or the one every tab shares.
                            val own = settings.ownLook(shelfTab)
                            Segmented(listOf(false, true), own, {
                                if (it) stringResource(R.string.studio_tab_own, tabName) else stringResource(R.string.studio_tab_shared)
                            }, { on ->
                                if (on != own) app.scope.launch(Dispatchers.Main.immediate) {
                                    app.settings.update { history.edit(it) { s -> s.withOwnLook(shelfTab, on) } }
                                }
                            }, Modifier.fillMaxWidth())
                            Text(stringResource(if (own) R.string.studio_tab_own_hint else R.string.studio_tab_shared_hint, tabName), style = UType.Muted)
                            StyleControls(settings, look, row.first().key, at, if (limited) 1 else rows.size, wallRow, { wallRow = it }, alignRow, { alignRow = it }, update, ::pick)
                        }
                        else -> Styles(settings, start, update) { select(null) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ObjectControls(o: Decor.Placed, put: (Decor.Placed) -> Unit, add: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        val label = Ornament.entries.firstOrNull { it.name == o.key }?.let { ornamentName(it) }
            ?: if (o.key.startsWith(Decor.FIND)) R.string.shelf_decor_finds else R.string.studio_item
        Text(stringResource(label), style = UType.Strong, modifier = Modifier.weight(1f))
        TextButton(onClick = { put(o.copy(key = "")) }) { Text(stringResource(R.string.decor_remove), color = U.c.accent) }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Chip(stringResource(R.string.studio_free), o.free, { if (!o.free) put(o.copy(x = 850)) })
        Chip(stringResource(R.string.studio_inline), !o.free, { if (o.free) put(o.copy(x = -1)) })
        if (o.free) Chip(stringResource(R.string.studio_flip), o.mirror, { put(o.copy(mirror = !o.mirror)) })
    }
    Text(stringResource(if (o.free) R.string.studio_drag else R.string.studio_between), style = UType.Muted)
    if (o.free) {
        SizeSlider(stringResource(R.string.book_size), o.scale, 40..180, "%") { put(o.copy(scale = it)) }
        SizeSlider(stringResource(R.string.studio_angle), o.angle, -180..180, "°") { put(o.copy(angle = it)) }
    }
    SoftButton(stringResource(R.string.studio_add), add, Modifier.fillMaxWidth(), icon = Icons.Rounded.Add)
}

@Composable
private fun Gallery(s: Settings, placed: List<Decor.Placed>, finds: Set<Trinket>, add: (String) -> Unit, pick: () -> Unit) {
    val used = placed.map { it.key }.toSet()
    SectionTitle(stringResource(R.string.studio_builtin))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Ornament.entries.filter { it.ready }.forEach { o ->
            Tile(stringResource(ornamentName(o)), false, { add(o.name) }, o.name in used) { Ornament(o.name) }
        }
    }
    if (finds.isNotEmpty()) {
        SectionTitle(stringResource(R.string.shelf_decor_finds))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            finds.sortedBy { it.ordinal }.forEach { t ->
                val k = Decor.FIND + t.name
                Tile(null, false, { add(k) }, k in used) { TrinketArt(t, Modifier.size(40.dp)) }
            }
        }
    }
    SectionTitle(stringResource(R.string.studio_mine))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        s.shelfImages.filter(Covers::isShelfImage).forEach { k ->
            Tile(stringResource(R.string.studio_item), false, { add(k) }, k in used) { Ornament(k) }
        }
        Tile(stringResource(R.string.studio_photo_tile), false, pick) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.AddPhotoAlternate, null, tint = U.c.accent, modifier = Modifier.size(34.dp))
            }
        }
    }
    Text(stringResource(R.string.studio_hint), style = UType.Muted)
}

/**
 * The look of the shelf, folded into sections, one open at a time, each saying in its header what it is set to. The
 * background and where the books stand can be for every shelf or for the chosen row (each section has its own switch);
 * the wood, the trim and the sizes are always for every shelf, and stand together under a heading that says so.
 */
@Composable
private fun StyleControls(
    s: Settings, look: PlankLook, rowKey: String, at: Int, rows: Int,
    wallRow: Boolean, onWallRow: (Boolean) -> Unit, alignRow: Boolean, onAlignRow: (Boolean) -> Unit,
    update: ChangeShelf, pick: (Upload) -> Unit,
) {
    var open by rememberSaveable { mutableStateOf("wall") }
    // A choice for every shelf would wipe the rows' own (withShelfOption): when there are such rows, ask.
    var replacing by remember { mutableStateOf<Pair<String, String>?>(null) }
    fun choose(property: String, own: Boolean, value: String) {
        val others = s.shelfOptions.count { (k, v) -> k.startsWith("$property:") && v != value }
        if (own) update { it.withShelfOption(property, rowKey, value) }
        else if (others > 0) replacing = property to value
        else update { it.withShelfOption(property, null, value) }
    }
    replacing?.let { (property, value) ->
        val others = s.shelfOptions.count { (k, v) -> k.startsWith("$property:") && v != value }
        AlertDialog(
            onDismissRequest = { replacing = null }, containerColor = U.c.bg,
            title = { Text(stringResource(if (property == "wall") R.string.studio_own_walls else R.string.studio_own_aligns), style = UType.Title) },
            text = { Text(pluralStringResource(R.plurals.studio_own_rows, others, others), style = UType.Body) },
            confirmButton = {
                TextButton(onClick = { update { it.withShelfOption(property, null, value) }; replacing = null }) {
                    Text(stringResource(R.string.studio_own_replace), style = UType.Button, color = U.c.accent)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    update { if (property == "wall") it.copy(shelfWall = value) else it.copy(shelfOptions = it.shelfOptions + (property to value)) }
                    replacing = null
                }) { Text(stringResource(R.string.studio_own_keep), style = UType.Button, color = U.c.accent) }
            },
        )
    }
    fun toggle(section: String) { open = if (open == section) "" else section }
    val wall = if (wallRow) s.shelfOptions["wall:$rowKey"] ?: s.shelfWall else s.shelfWall
    val alignment = if (alignRow) s.shelfAlignment(rowKey) else s.shelfOptions["align"] ?: "auto"
    val walls = listOf("" to R.string.studio_plain) + SHELF_WALLS
    val aligns = listOf("auto" to R.string.studio_auto, "left" to R.string.studio_left, "center" to R.string.studio_center, "right" to R.string.studio_right)
    val everyShelf = stringResource(R.string.studio_all_shelves)
    val thisRow = stringResource(R.string.studio_scope_row, at + 1)

    Fold(Icons.Rounded.Wallpaper, stringResource(R.string.studio_wall), stringResource(walls.firstOrNull { it.first == wall }?.second ?: R.string.studio_photo),
        open == "wall", { toggle("wall") }) {
        if (rows > 1) Segmented(listOf(false, true), wallRow, { if (it) thisRow else everyShelf }, onWallRow, Modifier.fillMaxWidth())
        walls.chunked(4).forEach { line ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(4 - line.size) { Spacer(Modifier.weight(1f)) }
            line.forEach { (key, name) ->
                val active = wall == key
                Column(Modifier.weight(1f).clip(U.RSm).background(U.c.surface2)
                    .border(if (active) 2.dp else 1.dp, if (active) U.c.accent else U.c.line, U.RSm)
                    .clickable { choose("wall", wallRow, key) }.padding(3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.fillMaxWidth().height(52.dp).clip(U.RSm).background(U.c.bg), contentAlignment = Alignment.Center) {
                        if (key.isEmpty()) Icon(Icons.Rounded.Block, null, tint = U.c.muted)
                        else ShelfWall(key, Modifier.matchParentSize())
                    }
                    Text(stringResource(name), style = UType.Small, color = if (active) U.c.accent else U.c.ink,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(vertical = 4.dp))
                }
            }
        }
        }
        Chip(stringResource(R.string.studio_photo), Covers.isShelfImage(wall), { pick(Upload.WALL) })
        if (!wallRow && wall.isNotEmpty() && rows > 1) Text(stringResource(R.string.studio_connected), style = UType.Muted)
    }
    Fold(Icons.AutoMirrored.Rounded.FormatAlignLeft, stringResource(R.string.studio_align), stringResource(aligns.firstOrNull { it.first == alignment }?.second ?: R.string.studio_auto),
        open == "align", { toggle("align") }) {
        if (rows > 1) Segmented(listOf(false, true), alignRow, { if (it) thisRow else everyShelf }, onAlignRow, Modifier.fillMaxWidth())
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            aligns.forEach { (key, name) ->
                Chip(stringResource(name), alignment == key, { choose("align", alignRow, key) })
            }
        }
    }

    SectionTitle(stringResource(R.string.studio_for_all))
    Fold(Icons.Rounded.Forest, stringResource(R.string.shelf_wood),
        if (s.shelfTexture.isNotEmpty()) stringResource(R.string.studio_texture) else stringResource(woodName(look.wood)),
        open == "wood", { toggle("wood") }) {
        // Each wood as a piece of its face: chosen by how it looks.
        SwatchGrid(Wood.entries, 4) { wd ->
            Swatch(stringResource(woodName(wd)), s.shelfTexture.isEmpty() && look.wood == wd, { update { it.copy(shelfWood = wd.name, shelfTexture = "") } }) {
                val face = remember(wd) { ShelfArt.named("wood_" + wd.art) }
                if (face != null) androidx.compose.foundation.Image(face, null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                else Column(Modifier.fillMaxWidth().align(Alignment.Center)) { Board(PlankLook(wd)) }
            }
        }
        Chip(stringResource(R.string.studio_texture), s.shelfTexture.isNotEmpty(), { pick(Upload.WOOD) })
    }
    Fold(Icons.Rounded.LocalFlorist, stringResource(R.string.shelf_trim), stringResource(trimName(look.trim)), open == "trim", { toggle("trim") }) {
        // Each trim as a little plank wearing it.
        SwatchGrid(Trim.entries, 3) { t ->
            Swatch(stringResource(trimName(t)), look.trim == t, { update { it.copy(shelfTrim = t.name) } }, height = 64.dp) {
                // The middle of a plank as wide as a phone's, at its real size: a tile-wide plank would shrink the garland.
                Column(Modifier.requiredWidth(300.dp).align(Alignment.TopCenter).padding(top = 8.dp)) {
                    Board(PlankLook(look.wood, t, texture = s.shelfTexture))
                }
            }
        }
    }
    // Both sizes in one place, each saying what it changes: the whole shelf, or the books on it.
    Fold(Icons.Rounded.AspectRatio, stringResource(R.string.studio_size), "${s.shelfZoom}% · ${s.shelfScale}%", open == "size", { toggle("size") }) {
        SizeSlider(stringResource(R.string.row_zoom), s.shelfZoom, Spines.ZOOM, "%") { v -> update { it.copy(shelfZoom = v) } }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(50, 75, 100, 125).forEach { percent ->
                Chip("$percent%", s.shelfZoom == percent, { update { it.copy(shelfZoom = percent) } })
            }
        }
        Text(stringResource(R.string.studio_zoom_hint), style = UType.Muted)
        SizeSlider(stringResource(R.string.shelf_book_size_all), s.shelfScale, Spines.SCALE, "%") { v -> update { it.copy(shelfScale = v) } }
        Text(stringResource(R.string.studio_scale_hint), style = UType.Muted)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(false to R.string.shelf_height_own, true to R.string.shelf_height_even).forEach { (e, label) ->
                Chip(stringResource(label), s.shelfEven == e, { update { it.copy(shelfEven = e) } })
            }
        }
    }
}

/**
 * A section that folds: its [icon], [title] and what it is set to ([value]) on a line to tap, its [content] under it
 * when [open]. Opened, it scrolls itself into view once it has unfolded.
 */
@Composable
private fun Fold(icon: ImageVector, title: String, value: String, open: Boolean, toggle: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val into = remember { BringIntoViewRequester() }
    var opened by remember { mutableStateOf(open) }
    LaunchedEffect(open) {
        // Not the section open from the start: only one the user opens.
        if (open && !opened) { delay(320); into.bringIntoView() }
        opened = open
    }
    Column(Modifier.fillMaxWidth().bringIntoViewRequester(into).clip(U.RMd).background(U.c.surface).border(1.dp, if (open) U.c.accent.copy(alpha = 0.5f) else U.c.line, U.RMd)) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = toggle).semantics { stateDescription = value }
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(34.dp).clip(CircleShape).background(U.c.accent.copy(alpha = if (open) 0.18f else 0.1f)),
                contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = U.c.accent, modifier = Modifier.size(19.dp))
            }
            Spacer(Modifier.width(12.dp))
            Text(title, style = UType.Strong, modifier = Modifier.weight(1f))
            Text(value, style = UType.Small.copy(color = U.c.muted), maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp).widthIn(max = 170.dp))
            Icon(if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = U.c.muted)
        }
        androidx.compose.animation.AnimatedVisibility(open) {
            Column(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
        }
    }
}

@Composable
private fun Styles(s: Settings, start: String, update: ChangeShelf, clear: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var removing by rememberSaveable { mutableStateOf<String?>(null) }
    val styles = remember(s.shelfScenes) { s.shelfScenes.mapNotNull { ShelfDesign.read(it) }.sortedBy { it.first } }
    val used = styles.any { it.first.equals(name.trim(), ignoreCase = true) }
    Text(stringResource(R.string.studio_saved_hint), style = UType.Muted)
    UTextField(name, { name = it.filterNot(Char::isISOControl).take(32) }, placeholder = stringResource(R.string.studio_name))
    if (used) Text(stringResource(R.string.studio_used), style = UType.Muted)
    PrimaryButton(stringResource(R.string.studio_save), {
        val label = name.trim()
        update { it.copy(shelfScenes = it.shelfScenes + ShelfDesign(it).save(label)) }
        name = ""
    }, enabled = name.isNotBlank() && !used)
    styles.forEach { (label, style) ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = UType.Strong, modifier = Modifier.weight(1f))
            if (style.applyTo(s) == s) Text(stringResource(R.string.studio_current), style = UType.Muted)
            else TextButton(onClick = { clear(); update(style::applyTo) }) {
                Text(stringResource(R.string.studio_apply), color = U.c.accent)
            }
            IconButton(onClick = { removing = label }) { Icon(Icons.Rounded.Delete, stringResource(R.string.delete), tint = U.c.muted) }
        }
    }
    val original = ShelfDesign.read(start)?.second
    if (original != null && original != ShelfDesign(s)) SoftButton(stringResource(R.string.studio_undo), {
        clear(); update(original::applyTo)
    })
    removing?.let { label ->
        ConfirmDialog(stringResource(R.string.studio_delete, label), stringResource(R.string.studio_delete_hint),
            stringResource(R.string.delete), {
                update { it.copy(shelfScenes = it.shelfScenes.filterNot { entry -> ShelfDesign.read(entry)?.first == label }.toSet()) }
                removing = null
            }, { removing = null }, danger = true)
    }
}

/** The studio's four sections: whole tiles with a picture each, so they read as places to go, not as options. */
@Composable
private fun StudioTabs(tab: Int, shown: Set<Int>, choose: (Int) -> Unit) {
    val sections = listOf(
        Icons.Rounded.LocalFlorist to R.string.studio_objects,
        Icons.Rounded.ViewWeek to R.string.studio_rows,
        Icons.Rounded.Wallpaper to R.string.studio_style,
        Icons.Rounded.Bookmarks to R.string.studio_scenes,
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        sections.forEachIndexed { i, (icon, label) ->
            if (i !in shown) return@forEachIndexed
            val on = tab == i
            val tint = if (on) U.c.onAccent else U.c.muted
            Column(
                Modifier.weight(1f).clip(U.RMd)
                    .background(if (on) U.c.accent else U.c.surface)
                    .then(if (on) Modifier else Modifier.border(1.dp, U.c.line, U.RMd))
                    .clickable { choose(i) }
                    .semantics { selected = on; role = androidx.compose.ui.semantics.Role.Tab }
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
                Spacer(Modifier.height(4.dp))
                Text(stringResource(label), color = tint, style = UType.Small.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold),
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** One choice drawn as what it looks like, with its name under it; the chosen one framed in the accent colour. */
@Composable
private fun RowScope.Swatch(label: String, active: Boolean, onClick: () -> Unit, height: androidx.compose.ui.unit.Dp = 40.dp, art: @Composable BoxScope.() -> Unit) {
    Column(
        Modifier.weight(1f).clip(U.RSm).background(U.c.surface2)
            .border(if (active) 2.dp else 1.dp, if (active) U.c.accent else U.c.line, U.RSm)
            .clickable(onClick = onClick).padding(3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().height(height).clip(U.RSm).background(U.c.bg), content = art)
        Text(label, style = UType.Small, color = if (active) U.c.accent else U.c.ink, maxLines = 1,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(vertical = 4.dp))
    }
}

/** [items] in rows of [across], each the same width: a picture's own size never decides how many fit. */
@Composable
private fun <T> SwatchGrid(items: List<T>, across: Int, cell: @Composable RowScope.(T) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items.chunked(across).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { cell(it) }
                repeat(across - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** Every row, by its first book and how many it holds: a tap goes there. */
@Composable
private fun RowPicker(rows: List<List<Spines.Group>>, at: Int, dismiss: () -> Unit, go: (Int) -> Unit) {
    AlertDialog(
        onDismissRequest = dismiss, containerColor = U.c.bg,
        title = { Text(stringResource(R.string.studio_rows_pick), style = UType.Title) },
        text = {
            val list = androidx.compose.foundation.lazy.rememberLazyListState(initialFirstVisibleItemIndex = (at - 2).coerceAtLeast(0))
            androidx.compose.foundation.lazy.LazyColumn(state = list, modifier = Modifier.heightIn(max = 460.dp)) {
                items(rows.size) { i ->
                    val all = rows[i].flatMap { it.books }
                    val on = i == at
                    Row(
                        Modifier.fillMaxWidth().clip(U.RSm).background(if (on) U.c.accent.copy(alpha = 0.12f) else Color.Transparent)
                            .clickable { go(i) }.padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("${i + 1}", style = UType.Strong.copy(color = if (on) U.c.accent else U.c.muted), modifier = Modifier.width(34.dp))
                        Column(Modifier.weight(1f)) {
                            Text(all.firstOrNull()?.title ?: "—", style = UType.Body, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (all.size > 1) Text(stringResource(R.string.studio_rows_more, all.last().title, books(all.size)),
                                style = UType.Small.copy(color = U.c.muted), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = dismiss) { Text(stringResource(R.string.cancel), style = UType.Button, color = U.c.accent) } },
    )
}
