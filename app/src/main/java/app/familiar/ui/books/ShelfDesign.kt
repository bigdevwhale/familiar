package app.familiar.ui.books

import androidx.compose.runtime.mutableStateOf
import app.familiar.data.Settings

/** A snapshot of appearance only. It never rewrites books, reading activity or the image library. */
internal data class ShelfDesign(
    val wood: String, val trim: String, val wall: String, val texture: String,
    val scale: Int, val even: Boolean, val decor: String,
    val zoom: Int, val breaks: Set<String>?, val options: Map<String, String>,
) {
    constructor(s: Settings) : this(s.shelfWood, s.shelfTrim, s.shelfWall, s.shelfTexture, s.shelfScale, s.shelfEven, s.shelfDecor, s.shelfZoom, s.shelfBreaks, s.shelfOptions)

    fun applyTo(s: Settings) = s.copy(
        shelfWood = wood, shelfTrim = trim, shelfWall = wall, shelfTexture = texture,
        shelfScale = scale, shelfEven = even, shelfDecor = decor,
        shelfZoom = zoom, shelfBreaks = breaks ?: s.shelfBreaks, shelfOptions = options,
    )

    // One header line per field, followed by the existing multiline decoration format.
    fun save(name: String): String {
        require(name.isNotBlank() && '\n' !in name && '\r' !in name)
        val extra = options.toSortedMap().entries.joinToString(",") { "${it.key}|${it.value}" }
        val layout = "v3:$scale:$zoom:" + breaks.orEmpty().sorted().joinToString(",") + ":" + extra
        return listOf(name.trim(), wood, trim, wall, texture, layout, even, decor).joinToString("\n")
    }

    companion object {
        fun read(entry: String): Pair<String, ShelfDesign>? {
            val p = entry.split('\n', limit = 8)
            if (p.size != 8 || p[0].isBlank()) return null
            // Older styles stored just the book size. They never owned any row boundaries.
            val layout = p[5].split(':', limit = 5)
            val modern = layout.size == 4 && layout[0] == "v2" || layout.size == 5 && layout[0] == "v3"
            val options = layout.getOrNull(4).orEmpty().split(',').filter { '|' in it }
                .associate { it.substringBefore('|') to it.substringAfter('|') }
            val scale = (if (modern) layout[1] else p[5]).toIntOrNull()?.takeIf { it in Spines.SCALE } ?: return null
            val zoom = if (modern) layout[2].toIntOrNull()?.takeIf { it in Spines.ZOOM } ?: return null else 100
            val breaks = if (modern) layout[3].split(',').filter { it.toLongOrNull() != null }.toSet() else null
            val even = p[6].toBooleanStrictOrNull() ?: return null
            return p[0] to ShelfDesign(p[1], p[2], p[3], p[4], scale, even, p[7], zoom, breaks, options)
        }
    }
}

/** Called inside the settings store's serialized edit, so rapid taps still undo one at a time. */
internal class ShelfHistory {
    private data class Step(val design: ShelfDesign, val styles: Set<String>)
    private val steps = ArrayDeque<Step>()
    val canUndo = mutableStateOf(false)

    fun edit(before: Settings, change: (Settings) -> Settings): Settings {
        val after = change(before)
        val step = Step(ShelfDesign(before), before.shelfScenes)
        if (step.design != ShelfDesign(after) || step.styles != after.shelfScenes) {
            if (steps.size == 40) steps.removeFirst()
            steps.addLast(step)
            canUndo.value = true
        }
        return after
    }

    fun undo(current: Settings): Settings {
        val step = steps.removeLastOrNull() ?: return current
        canUndo.value = steps.isNotEmpty()
        return step.design.applyTo(current).copy(shelfScenes = step.styles)
    }
}

/** A global choice clears only that property's overrides. A blank wall is a valid override. */
internal fun Settings.withShelfOption(property: String, row: String?, value: String): Settings {
    if (row != null) return copy(shelfOptions = shelfOptions + ("$property:$row" to value))
    val rest = shelfOptions.filterKeys { !it.startsWith("$property:") }
    return if (property == "wall") copy(shelfWall = value, shelfOptions = rest)
    else copy(shelfOptions = rest + (property to value))
}

/*
 * A tab of the shelf may have a look of its own: its wood, trim, background and wood picture, kept in shelfOptions
 * under its key (a hash: the name of a reader's own shelf may hold anything). The rest is shared by every tab.
 */
private fun tabKey(view: String) = "tab." + Integer.toHexString(view.hashCode())

internal fun Settings.ownLook(view: String) = shelfOptions[tabKey(view)] == "1"

/** The settings as [view] shows them: its own look over the shared one, when it has one. */
internal fun Settings.forTab(view: String): Settings {
    if (!ownLook(view)) return this
    val k = tabKey(view)
    return copy(
        shelfWood = shelfOptions["$k.wood"] ?: shelfWood, shelfTrim = shelfOptions["$k.trim"] ?: shelfTrim,
        shelfWall = shelfOptions["$k.wall"] ?: shelfWall, shelfTexture = shelfOptions["$k.texture"] ?: shelfTexture,
    )
}

/** Gives [view] a look of its own, starting from the shared one, or takes it away. */
internal fun Settings.withOwnLook(view: String, own: Boolean): Settings {
    val k = tabKey(view)
    val rest = shelfOptions.filterKeys { it != k && !it.startsWith("$k.") }
    return if (!own) copy(shelfOptions = rest)
    else copy(shelfOptions = rest + (k to "1") + ("$k.wood" to shelfWood) + ("$k.trim" to shelfTrim) +
        ("$k.wall" to shelfWall) + ("$k.texture" to shelfTexture))
}

/** A change made while [view] is shown: to its own look when it has one, the shared one otherwise. */
internal fun Settings.editTab(view: String, change: (Settings) -> Settings): Settings {
    if (!ownLook(view)) return change(this)
    val after = change(forTab(view))
    val k = tabKey(view)
    return after.copy(
        shelfWood = shelfWood, shelfTrim = shelfTrim, shelfWall = shelfWall, shelfTexture = shelfTexture,
        shelfOptions = after.shelfOptions + ("$k.wood" to after.shelfWood) + ("$k.trim" to after.shelfTrim) +
            ("$k.wall" to after.shelfWall) + ("$k.texture" to after.shelfTexture),
    )
}

/** Rows set by hand and swiped sideways when longer than the screen, instead of wrapped at its width. */
internal val Settings.shelfWide get() = shelfOptions["wide"] == "1"

internal fun Settings.shelfAlignment(key: String) = shelfOptions["align:$key"] ?: shelfOptions["align"] ?: "auto"

/** Every uninterrupted run of the same wallpaper shares one crop, even after individual edits. */
internal fun shelfLooks(s: Settings, keys: List<String>): List<PlankLook> {
    val common = PlankLook.of(s.shelfWood, s.shelfTrim, s.shelfWall, s.shelfTexture)
    val walls = keys.map { s.shelfOptions["wall:$it"] ?: common.wall }
    return buildList {
        var start = 0
        while (start < keys.size) {
            var end = start + 1
            while (end < keys.size && walls[end] == walls[start]) end++
            for (i in start until end) {
                add(PlankLook(common.wood, common.trim, walls[i], common.texture,
                    s.shelfAlignment(keys[i]), i - start, end - start))
            }
            start = end
        }
    }
}
