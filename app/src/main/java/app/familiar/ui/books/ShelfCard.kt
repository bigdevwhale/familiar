package app.familiar.ui.books

import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.familiar.R
import app.familiar.data.Covers
import app.familiar.data.Settings
import app.familiar.ui.books
import app.familiar.ui.components.PrimaryButton
import app.familiar.ui.den.Postcard
import app.familiar.ui.share.CardOptions
import app.familiar.ui.share.Cards
import app.familiar.ui.theme.U
import app.familiar.ui.theme.UType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class CardWall(val label: Int) {
    ROWS(R.string.card_wall_rows), NONE(R.string.studio_plain),
    UPPER(R.string.card_wall_upper), FULL(R.string.card_wall_full);

    val expanded get() = this == UPPER || this == FULL
}

// Put the first illustrated row first. Only offer personal photos from rows included on the card.
internal fun cardWallChoices(looks: List<PlankLook>) =
    (looks.map { it.wall }.filter { shelfWallResource(it) != null || Covers.isShelfImage(it) } +
        SHELF_WALLS.map { it.first }).distinct()

@Composable
internal fun ShelfCardPreview(
    settings: Settings, rows: List<List<Spines.Group>>, floating: Map<String, List<Decor.Placed>>,
    initial: IntRange, capacity: Int, width: Dp, dismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var indices by remember(rows.size, initial, capacity) { mutableStateOf(initial.toList()) }
    var selecting by remember { mutableStateOf(false) }
    val chosen = remember(rows, indices) { indices.map(rows::get) }
    val books = chosen.sumOf { row -> row.sumOf { group -> group.pieces.sumOf { it.books.size } } }
    val caption = when {
        indices.size == 1 -> stringResource(R.string.studio_row, indices.first() + 1, rows.size)
        indices.last() - indices.first() + 1 == indices.size ->
            stringResource(R.string.studio_rows_range, indices.first() + 1, indices.last() + 1, rows.size)
        else -> stringResource(R.string.card_rows_list, indices.joinToString(", ") { (it + 1).toString() })
    }
    val looks = remember(chosen, settings) { shelfLooks(settings, chosen.map { it.first().key }) }
    val walls = remember(looks) { cardWallChoices(looks) }
    val hasWall = looks.any { it.wall.isNotEmpty() }
    var mode by remember { mutableStateOf(CardWall.ROWS) }
    val activeMode = if (!hasWall && mode == CardWall.ROWS) CardWall.NONE else mode
    var preferred by remember { mutableStateOf<String?>(null) }
    val wall = preferred?.takeIf { it in walls } ?: walls.first()
    val showWalls = activeMode == CardWall.ROWS
    var snapshot by remember(chosen, settings.shelfZoom, showWalls) { mutableStateOf<Bitmap?>(null) }
    var manualFormat by remember { mutableStateOf<Cards.Format?>(null) }
    val source = snapshot
    val format = manualFormat ?: if (source?.let { it.height > it.width } ?: (chosen.size > 1))
        Cards.Format.STORY else Cards.Format.POST
    var style by remember { mutableStateOf(Cards.Style.NIGHT) }
    var exporting by remember { mutableStateOf(false) }
    // A changed format/style invalidates the previous preview immediately, even while rendering.
    val image = if (source == null) null else key(source, format, style, activeMode, wall) {
        val result by produceState<Bitmap?>(null) {
            try {
                value = withContext(Dispatchers.Default) {
                    val backdrop = if (activeMode.expanded) {
                        val resource = shelfWallResource(wall)
                        val bitmap = if (resource != null) WallArt.load(context, resource)?.asAndroidBitmap()
                            else Covers.load(context, wall, localOnly = true)?.asAndroidBitmap()
                        if (bitmap == null) null else Cards.ShelfBackdrop(bitmap, activeMode == CardWall.FULL, 0.5f)
                    } else null
                    Cards.drawShelf(context, source, books, format, style, backdrop)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                Toast.makeText(context, R.string.studio_failed, Toast.LENGTH_SHORT).show()
                dismiss()
            }
        }
        result
    }
    Dialog(onDismissRequest = dismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(contentAlignment = Alignment.Center) {
            if (source == null) key(chosen, showWalls) {
                Box(Modifier.matchParentSize().clearAndSetSemantics {}) {
                    ShelfSnapshot(settings, chosen, floating, width, looks, showWalls, { snapshot = it }, dismiss)
                }
            }
            Surface(Modifier.padding(12.dp).widthIn(max = 520.dp), shape = U.RLg, color = U.c.surface) {
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val limit = (maxHeight - if (rows.size > 1) 338.dp else 312.dp).coerceIn(200.dp, 640.dp)
                    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(R.string.studio_preview), style = UType.Title)
                        if (rows.size > 1) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(caption, style = UType.Body, modifier = Modifier.weight(1f),
                                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                                TextButton(onClick = { selecting = true }, enabled = !exporting) {
                                    Text(stringResource(R.string.card_pick_rows), style = UType.Button, color = U.c.accent)
                                }
                            }
                        } else Text(caption, style = UType.Muted)
                        Spacer(Modifier.height(10.dp))
                        Box(Modifier.heightIn(max = limit).aspectRatio(format.w.toFloat() / format.h),
                            contentAlignment = Alignment.Center) {
                            if (image != null) Image(image.asImageBitmap(), caption, Modifier.fillMaxSize())
                            else CircularProgressIndicator(color = U.c.accent)
                        }
                        Spacer(Modifier.height(12.dp))
                        CardWallOptions(activeMode, hasWall, walls, wall, !exporting, { mode = it }, { preferred = it })
                        Spacer(Modifier.height(8.dp))
                        CardOptions(format, style, { if (!exporting) manualFormat = it }, { if (!exporting) style = it })
                        Spacer(Modifier.height(12.dp))
                        PrimaryButton(stringResource(R.string.share), {
                            if (exporting || image == null) return@PrimaryButton
                            exporting = true
                            scope.launch {
                                try {
                                    val file = withContext(Dispatchers.IO) {
                                        Postcard.save(context, image, "shelf-${System.currentTimeMillis()}.png")
                                    }
                                    Postcard.send(context, file)
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (_: Exception) {
                                    Toast.makeText(context, R.string.studio_share_failed, Toast.LENGTH_SHORT).show()
                                } finally {
                                    exporting = false
                                }
                            }
                        }, Modifier.fillMaxWidth(), enabled = image != null && !exporting, icon = Icons.Rounded.Share)
                        if (exporting) LinearProgressIndicator(Modifier.fillMaxWidth(), color = U.c.accent)
                        TextButton(onClick = dismiss, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.studio_back_to_editor), style = UType.Button, color = U.c.accent)
                        }
                    }
                }
            }
        }
        if (selecting) RowPicker(rows, indices, capacity, { indices = it }) { selecting = false }
    }
}

@Composable
private fun CardWallOptions(
    mode: CardWall, hasWall: Boolean, walls: List<String>, wall: String, enabled: Boolean,
    onMode: (CardWall) -> Unit, onWall: (String) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) {
            Row(Modifier.fillMaxWidth().clip(U.RSm).background(U.c.surface2).border(1.dp, U.c.line, U.RSm)
                .clickable(enabled = enabled) { open = true }.heightIn(min = 48.dp).padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically) {
                if (!mode.expanded) Text(stringResource(R.string.backdrop_title), style = UType.Body,
                    color = U.c.muted, modifier = Modifier.weight(1f))
                Text(stringResource(mode.label), style = UType.Button, color = U.c.accent,
                    modifier = if (mode.expanded) Modifier.weight(1f) else Modifier)
                Icon(Icons.Rounded.KeyboardArrowDown, null, tint = U.c.accent)
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = U.c.surface2) {
                CardWall.entries.filter { hasWall || it != CardWall.ROWS }.forEach { option ->
                    DropdownMenuItem(text = {
                        Text(stringResource(option.label), style = UType.Button,
                            color = if (mode == option) U.c.accent else U.c.ink)
                    }, onClick = { onMode(option); open = false })
                }
            }
        }
        if (mode.expanded) {
            Spacer(Modifier.width(6.dp))
            LazyRow(Modifier.widthIn(max = 148.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                items(walls, key = { it }) { key ->
                    val name = stringResource(SHELF_WALLS.firstOrNull { it.first == key }?.second ?: R.string.studio_photo)
                    Box(Modifier.size(46.dp).clip(U.RSm)
                        .border(if (key == wall) 2.dp else 1.dp, if (key == wall) U.c.accent else U.c.line, U.RSm)
                        .semantics { contentDescription = name }
                        .selectable(key == wall, enabled = enabled, role = Role.RadioButton) { onWall(key) }
                        .padding(3.dp).clip(U.RSm)) {
                        ShelfWall(key, Modifier.matchParentSize())
                    }
                }
            }
        }
    }
}

/** Recompose just the chosen planks. The editor keeps its own selection and scroll position. */
@Composable
private fun ShelfSnapshot(
    settings: Settings, chosen: List<List<Spines.Group>>, floating: Map<String, List<Decor.Placed>>,
    width: Dp, looks: List<PlankLook>, showWalls: Boolean, ready: (Bitmap) -> Unit, dismiss: () -> Unit,
) {
    val context = LocalContext.current
    val layer = rememberGraphicsLayer()
    val recorded = remember { CompletableDeferred<Unit>() }
    var prepared by remember { mutableStateOf(false) }
    LaunchedEffect(layer) {
        val kept = mutableMapOf<String, ImageBitmap>()
        try {
            // Rows from other pages may never have been composed. Warm their local artwork first.
            val assets = buildSet {
                for ((i, row) in chosen.withIndex()) {
                    if (showWalls && Covers.isShelfImage(looks[i].wall)) add(looks[i].wall)
                    if (Covers.isShelfImage(looks[i].texture)) add(looks[i].texture)
                    floating[row.first().key].orEmpty().forEach { if (Covers.isShelfImage(it.key)) add(it.key) }
                    row.forEach { group -> group.pieces.forEach { piece ->
                        piece.ornament?.let { if (Covers.isShelfImage(it.key)) add(it.key) }
                        piece.books.forEach { add(it.spinePicture ?: it.cover) }
                    } }
                }
            }
            // Held until the capture, so loading the last ones can't push the first out of memory.
            for (asset in assets) if (asset.isNotBlank()) {
                (Covers.cached(asset) ?: Covers.load(context, asset, localOnly = true))?.let { kept[asset] = it }
            }
            Covers.pin(kept)
            if (showWalls) for (look in looks) shelfWallResource(look.wall)?.let { WallArt.load(context, it) }
            prepared = true
            recorded.await()
            val bitmap = layer.toImageBitmap().asAndroidBitmap()
            ready(if (bitmap.config == Bitmap.Config.HARDWARE) withContext(Dispatchers.Default) {
                checkNotNull(bitmap.copy(Bitmap.Config.ARGB_8888, false))
            } else bitmap)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Toast.makeText(context, R.string.studio_failed, Toast.LENGTH_SHORT).show()
            dismiss()
        } finally {
            Covers.unpin(kept.keys)
        }
    }
    if (!prepared) return
    CompositionLocalProvider(LocalShelfDrag provides null) {
        Column(Modifier.requiredWidth(width).wrapContentHeight(Alignment.Top, unbounded = true).drawWithContent {
            layer.record { this@drawWithContent.drawContent() }
            recorded.complete(Unit)
        }.padding(vertical = 8.dp)) {
            ShelfZoom(settings.shelfZoom) {
                // A row longer than the card (swiped sideways on the shelf) goes on in the rows under it.
                val room = Spines.room(width.value.toInt(), settings.shelfZoom)
                val laid = remember(chosen, room) { chosen.flatMapIndexed { i, row -> Spines.planks(row, room).map { it to i } } }
                val things = remember(laid, floating, settings) {
                    if (laid.size == chosen.size) floating
                    else floatingByRow(laid.map { it.first }, Decor.parse(settings.shelfDecor), room + 12, settings)
                }
                laid.forEachIndexed { k, (row, i) ->
                    if (k > 0 && looks[laid[k - 1].second].wall.isEmpty()) Spacer(Modifier.height(12.dp))
                    val original = looks[i]
                    val look = if (showWalls) original else PlankLook(original.wood, original.trim,
                        texture = original.texture, alignment = original.alignment)
                    Plank(row, {}, look = look, floating = things[row.first().key].orEmpty(), tall = true)
                }
            }
        }
    }
}

/** Row indices are zero-based. The postcard always follows shelf order, regardless of tap order. */
internal fun cardRows(picked: Set<Int>, count: Int, limit: Int): List<Int>? =
    picked.takeIf { it.size in 1..limit && it.all { index -> index in 0 until count } }?.sorted()

@Composable
private fun RowPicker(
    rows: List<List<Spines.Group>>, current: List<Int>, capacity: Int,
    apply: (List<Int>) -> Unit, dismiss: () -> Unit,
) {
    var picked by remember { mutableStateOf(current.toSet()) }
    val ordered = cardRows(picked, rows.size, capacity)
    val context = LocalContext.current
    val limit = stringResource(R.string.card_rows_limit, capacity)
    val total = picked.sumOf { i -> rows[i].sumOf { it.books.size } }
    AlertDialog(
        onDismissRequest = dismiss, containerColor = U.c.surface,
        title = { Text(stringResource(R.string.card_pick_rows), style = UType.Title) },
        text = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${picked.size} / ${rows.size} · " + books(total), style = UType.Strong, modifier = Modifier.weight(1f))
                    if (picked.isNotEmpty()) {
                        TextButton(onClick = { picked = emptySet() }) {
                            Text(stringResource(R.string.card_rows_clear), color = U.c.accent)
                        }
                    } else if (rows.size <= capacity) {
                        TextButton(onClick = { picked = rows.indices.toSet() }) {
                            Text(stringResource(R.string.rows_all), color = U.c.accent)
                        }
                    }
                }
                if (rows.size > capacity) Text(limit, style = UType.Muted)
                LazyColumn(Modifier.weight(1f, fill = false)) {
                    items(rows.indices.toList()) { i ->
                        val on = i in picked
                        val titles = remember(rows, i) { rows[i].flatMap { it.books }.joinToString(" · ") { it.title } }
                        Row(Modifier.fillMaxWidth().toggleable(on, role = Role.Checkbox) {
                            when {
                                on -> picked = picked - i
                                picked.size < capacity -> picked = picked + i
                                else -> Toast.makeText(context, limit, Toast.LENGTH_SHORT).show()
                            }
                        }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(R.string.card_row_number, i + 1), style = UType.Strong,
                                    color = if (on) U.c.accent else U.c.ink)
                                Text(titles.ifEmpty { stringResource(R.string.studio_builtin) },
                                    style = UType.Muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            Checkbox(checked = on, onCheckedChange = null, modifier = Modifier.padding(start = 10.dp),
                                colors = CheckboxDefaults.colors(checkedColor = U.c.accent, uncheckedColor = U.c.muted))
                        }
                        if (i < rows.lastIndex) HorizontalDivider(color = U.c.line)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = ordered != null, onClick = {
                if (ordered != null) { apply(ordered); dismiss() }
            }) { Text(stringResource(R.string.done), color = if (ordered == null) U.c.faint else U.c.accent) }
        },
        dismissButton = {
            TextButton(onClick = dismiss) { Text(stringResource(R.string.cancel), color = U.c.muted) }
        },
    )
}
