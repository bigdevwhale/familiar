package app.familiar

import androidx.compose.ui.geometry.Rect
import app.familiar.data.Book
import app.familiar.data.Pet
import app.familiar.data.Settings
import app.familiar.domain.*
import app.familiar.ui.books.*
import org.junit.Assert.*
import org.junit.Test

class ShelfStudioTest {
    @Test fun postcardOffersOnlySelectedRowsPhotosAndKeepsTheFirstWall() {
        val photo = "shelf:" + "a".repeat(64)
        val rows = listOf(PlankLook(), PlankLook(wall = "fern"), PlankLook(wall = photo), PlankLook(wall = "fern"))
        assertEquals(listOf("fern", photo, "dusk", "honey", "spring", "summer", "autumn", "winter", "night", "sea", "damask", "rain"), cardWallChoices(rows))
        assertEquals(listOf("dusk", "fern", "honey", "spring", "summer", "autumn", "winter", "night", "sea", "damask", "rain"), cardWallChoices(rows.take(1)))
        assertEquals(listOf(photo, "fern", "dusk", "honey", "spring", "summer", "autumn", "winter", "night", "sea", "damask", "rain"), cardWallChoices(rows.drop(2)))
    }

    @Test fun oldBookendsAndFreeObjectsRoundTripTogether() {
        val old = Decor.parse("17|5|DRAGON").single()
        assertFalse(old.free)
        val floating = Decor.Placed(18, 7, "VIXEN", 650, 200, 125, -30, true)
        val both = listOf(old, floating)
        assertEquals(both, Decor.parse(Decor.encode(both)))
        val malformed = Decor.parse("88|0|VIXEN|9999|-23|655|262|1").single()
        assertEquals(Decor.Placed(88, 0, "VIXEN", 1000, 0, 180, 180, true), malformed)
    }

    @Test fun positionsAreBoundedAndIndependentOfScreenWidth() {
        val o = Decor.Placed(1, 0, "VIXEN", 250, 500)
        for (width in listOf(260, 560)) {
            val space = ShelfSpace(Spines.groups(volumes().take(1)), width)
            val room = width - space.bounds(o).width
            // Put down where it stands, it stays there; halfway along is halfway on any screen.
            assertEquals(o, space.bounds(o).let { space.at(o, it.left, it.top) })
            assertEquals(500, space.at(o, room / 2, 0f).x)
            assertEquals(o.copy(x = 1000, y = 0), space.at(o, 4000f, -900f))
            assertEquals(o.copy(x = 0, y = 1000), space.at(o, -400f, 9000f))
        }
    }

    @Test fun freeObjectFollowsBookThroughReflowAndFilteringWithoutTakingSpace() {
        val books = (1L..4L).map { Book(id = it, title = "B", pages = 100, genre = "FANTASY", added = it, thick = 25) }
        val decor = listOf(Decor.Placed(18, 3, "VIXEN", 650, 200))
        fun planks(room: Int) = Spines.planks(Spines.groups(books, decor = decor), room)
        assertEquals(2, planks(52).size)
        assertEquals(setOf("b3"), floatingByRow(planks(52), decor, 64).keys)
        assertEquals(setOf("b1"), floatingByRow(planks(160), decor, 172).keys)
        assertTrue(floatingByRow(planks(52).take(1), decor, 64).isEmpty())
    }

    @Test fun restoreDoesNotRewindReadingOrPurchases() {
        val s = Settings(shelfDecor = "1|5|OWL\n2|6|PLANT", shelfScale = 85, shelfWall = "dusk", shelfEven = true)
        val saved = ShelfDesign(s).save("Вечер | окно")
        val (name, style) = ShelfDesign.read(saved)!!
        assertEquals("Вечер | окно", name)
        val other = Settings(spent = 759, dailyGoal = 41)
        assertEquals(s.copy(spent = 759, dailyGoal = 41), style.applyTo(other))
        assertNull(ShelfDesign.read("broken"))
        assertEquals(ShelfDesign(Settings()), ShelfDesign.read(ShelfDesign(Settings()).save("Empty"))!!.second)
    }

    private fun volumes() = (1L..8L).map {
        Book(id = it, title = "Volume $it", pages = 100, genre = "FANTASY", added = it, thick = 42, tall = 160)
    }

    @Test fun sparseRowsCenterBooksButLeaveDecorAndSeriesTogether() {
        val loose = Spines.groups(volumes().take(2))
        val (left, gap) = rowSpacing(loose, 300, emptyList())
        assertTrue(gap > Spines.GAP)
        assertEquals(300, left * 2 + 84 + gap)
        val obstacle = Rect(6f, 0f, 95f, 80f)
        val (offset, _) = rowSpacing(loose, 300, listOf(obstacle))
        assertTrue(offset > obstacle.right)
        assertEquals(0 to Spines.GAP, rowSpacing(loose, 92, emptyList()))
        val series = Spines.groups(volumes().take(2).map { it.copy(series = "Cycle") })
        assertEquals(107 to Spines.GAP, rowSpacing(series, 300, emptyList()))
    }

    @Test fun adjacentSeriesShareSpareSpaceWithoutOverlappingPlates() {
        val books = volumes().mapIndexed { i, book ->
            book.copy(thick = 14, series = when (i) {
                0, 1 -> "Хроника убийцы короля"
                2, 3 -> "Шерлок Холмс"
                6, 7 -> "Last series"
                else -> ""
            })
        }
        val groups = Spines.groups(books)
        val slots = plateSlots(groups, 20, 230)
        assertEquals(3, slots.size)
        assertEquals(0, slots.first().left)
        assertEquals(230, slots.last().right)
        assertTrue(slots.zipWithNext().all { (a, b) -> a.right + 4 <= b.left })
        assertTrue(slots.all { it.centre in it.left..it.right })
        assertEquals(1, plateSlots(groups.take(1), 100, 230).size)
    }

    @Test fun undoOnlyRestoresEditorChangesAndSkipsNoOps() {
        val history = ShelfHistory()
        val initial = Settings(shelfDecor = "1|5|OWL")
        val zoomed = history.edit(initial) { it.copy(shelfZoom = 60, shelfBreaks = setOf("3")) }
        val decorated = history.edit(zoomed) { it.copy(shelfDecor = "2|5|PLANT", shelfWall = "fern") }
        val saved = history.edit(decorated) { it.copy(shelfScenes = setOf("new")) }
        history.edit(saved) { it }
        assertTrue(history.canUndo.value)
        val newer = saved.copy(spent = 234, shelfImages = setOf("shelf:photo"))
        val first = history.undo(newer)
        assertEquals(newer.copy(shelfScenes = emptySet()), first)
        assertEquals(zoomed.copy(spent = 234, shelfImages = newer.shelfImages), history.undo(first))
        assertEquals(initial, history.undo(zoomed))
        assertFalse(history.canUndo.value)
        assertEquals(initial, history.undo(initial))
    }

    @Test fun addingRotatingAndDraggingFindsFreeSpace() {
        val space = ShelfSpace(Spines.groups(volumes().take(2)), 360)
        val plant = Decor.Placed(1, 2, "PLANT", 940, scale = 139)
        val candles = space.place(Decor.Placed(2, 2, "CANDLES", 940), listOf(plant), adding = true)!!
        val owl = space.place(Decor.Placed(3, 2, "OWL", 940, scale = 129), listOf(plant, candles), adding = true)!!
        assertEquals(0, owl.y)
        assertTrue(space.bounds(owl).left >= 92)
        val dragged = space.place(owl.copy(x = 940, angle = 45), listOf(plant, candles, owl))!!
        assertFalse(space.bounds(dragged).overlaps(space.bounds(plant)))
        assertFalse(space.bounds(dragged).overlaps(space.bounds(candles)))
        assertFalse(space.bounds(plant).overlaps(space.bounds(candles)))
        assertEquals(plant, space.place(plant, listOf(plant, candles, owl)))
    }

    @Test fun crowdedRowsRejectAnEditAndReflowResolvesOldCollisions() {
        val space = ShelfSpace(Spines.groups(volumes().take(1)), 104)
        val plant = Decor.Placed(1, 1, "PLANT", 500, scale = 180)
        val other = plant.copy(id = 2, key = "LAMP")
        assertNull(space.place(other, listOf(plant), adding = true))
        val compact = space.arrange(listOf(plant, other))
        assertFalse(space.bounds(compact.first()).overlaps(space.bounds(compact.last())))
        val wider = ShelfSpace(Spines.groups(volumes()), 430)
        val adjusted = wider.arrange(listOf(plant, other))
        assertEquals(plant, adjusted.first())
        assertFalse(wider.bounds(adjusted.first()).overlaps(wider.bounds(adjusted.last())))
    }

    @Test fun zoomFitsMoreHandSizedBooksWithoutModifyingThem() {
        val books = volumes()
        val pieces = Spines.groups(books, decor = listOf(Decor.Placed(123, 2, "PLANT")))
        val normal = Spines.planks(pieces, Spines.room(300, 100))
        val small = Spines.planks(pieces, Spines.room(300, 50))
        assertEquals(2, normal.size)
        assertEquals(1, small.size)
        assertEquals(books, small.flatten().flatMap { it.books })
        assertEquals(1, small.flatten().flatMap { it.pieces }.count { it.ornament != null })
        assertEquals(288, Spines.room(300, 100))
        assertEquals(738, Spines.room(300, 40))
        assertEquals(228, Spines.room(300, 125))
    }

    @Test fun balancingRedistributesEveryVisibleRowAndKeepsHiddenBreaks() {
        val s = Settings(shelfBreaks = setOf("2", "7", "99"))
        fun rows(settings: Settings) = Spines.planks(
            Spines.groups(volumes(), breaks = settings.shelfBreaks.map { it.toLong() }.toSet()),
            Spines.room(300, settings.shelfZoom),
        )
        val three = requireNotNull(arrangeRows(rows(s), s, 3, 300))
        assertEquals(listOf(3, 3, 2), rows(three).map { rowStarts(it).size })
        assertEquals(setOf("4", "7", "99"), three.shelfBreaks)
        val one = requireNotNull(arrangeRows(rows(three), three, 1, 300))
        assertEquals(1, rows(one).size)
        assertTrue(one.shelfZoom in 40..99)
        assertEquals(setOf("99"), one.shelfBreaks)
        assertEquals(volumes(), rows(one).flatten().flatMap { it.books })
    }

    @Test fun postcardCanSkipRowsAndCrossPagesWithoutChangingShelfOrder() {
        val groups = Spines.planks(Spines.groups(volumes()), 44)
        val settings = Settings(shelfWall = "fern").withShelfOption("wall", "b2", "dusk")
        val indices = requireNotNull(cardRows(linkedSetOf(4, 0, 2), groups.size, 3))
        val chosen = indices.map(groups::get)
        assertEquals(listOf(1L, 3L, 5L), chosen.flatten().flatMap { it.books }.map { it.id })
        val looks = shelfLooks(settings, chosen.map { it.first().key })
        assertEquals(listOf(0, 1, 2), looks.map { it.slice })
        assertTrue(looks.all { it.slices == 3 && it.wall == "fern" })
        assertEquals(8, groups.size)
        assertEquals("dusk", settings.shelfOptions["wall:b2"])
        assertNull(cardRows(emptySet(), groups.size, 3))
        assertNull(cardRows(setOf(0, 1, 2, 3), groups.size, 3))
        assertNull(cardRows(setOf(8), groups.size, 3))
        assertEquals(listOf(7), cardRows(setOf(7), groups.size, 1))
    }

    @Test fun mergeFromEitherRowKeepsBothBooksZoomAndHiddenBreaks() {
        val settings = Settings(shelfZoom = 75, shelfBreaks = setOf("2", "99"), shelfDecor = "1|2|OWL|710|0|100|0|0")
        val rows = Spines.planks(Spines.groups(volumes().take(2), breaks = setOf(2L)), 348)
        assertEquals(2, rows.size)
        for (index in rows.indices) {
            assertEquals(settings.copy(shelfBreaks = setOf("99")), mergeRow(rows, settings, index, 348))
        }
    }

    @Test fun mergingTheLastRowLeavesTheOthersInPlaceAndFitsAutomaticWraps() {
        val settings = Settings(shelfBreaks = setOf("3", "6"))
        val groups = Spines.groups(volumes(), breaks = setOf(3L, 6L))
        val rows = Spines.planks(groups, Spines.room(200, 100))
        val merged = requireNotNull(mergeRow(rows, settings, 2, 200))
        assertEquals(setOf("3"), merged.shelfBreaks)
        assertTrue(merged.shelfZoom in 40..99)
        val automatic = Spines.planks(Spines.groups(volumes()), Spines.room(200, 100))
        assertEquals(2, automatic.size)
        assertTrue(requireNotNull(mergeRow(automatic, Settings(), 1, 200)).shelfZoom < 100)
        assertNull(mergeRow(automatic, Settings(), 1, 100))
    }

    @Test fun aSharedBackdropClearsWallOverridesButKeepsIndividualBookAlignment() {
        val keys = listOf("b1", "b3")
        val s = Settings(shelfWall = "fern").withShelfOption("wall", "b3", "honey")
            .withShelfOption("align", "b3", "right")
        val second = shelfLooks(s, keys).last()
        assertEquals("honey", second.wall)
        assertEquals(1, second.slices)
        assertEquals("right", second.alignment)
        val shared = s.withShelfOption("wall", null, "fern")
        assertEquals("right", shared.shelfAlignment("b3"))
        val panorama = shelfLooks(shared, keys)
        assertEquals(listOf("fern", "fern"), panorama.map { it.wall })
        assertEquals(listOf(0, 1), panorama.map { it.slice })
        assertTrue(panorama.all { it.slices == 2 })
        val joined = shelfLooks(s.withShelfOption("wall", "b3", "fern"), keys)
        assertEquals(listOf(0, 1), joined.map { it.slice })
        assertTrue(joined.all { it.slices == 2 })
        val custom = s.withShelfOption("wall", "b1", "shelf:" + "a".repeat(64)).withShelfOption("wall", "b2", "")
        assertEquals(custom, ShelfDesign.read(ShelfDesign(custom).save("Sunset"))!!.second.applyTo(Settings()))
        assertTrue(ShelfDesign.read("Prior\nOAK\nIVY\nfern\n\nv2:90:75:2,3\nfalse\n")!!.second.options.isEmpty())
    }

    @Test fun manualAlignmentCanOverrideAutomaticCentering() {
        val books = Spines.groups(volumes().take(2))
        assertEquals(0, rowSpacing(books, 300, emptyList(), "left").first)
        assertEquals(107, rowSpacing(books, 300, emptyList(), "center").first)
        assertEquals(214, rowSpacing(books, 300, emptyList(), "right").first)
        val globe = Rect(240f, 0f, 298f, 82f)
        val aligned = rowSpacing(books, 300, listOf(globe), "right").first
        assertEquals(144, aligned) // 6dp margin + 144dp offset + 86dp books + 4dp clearance
        val s = Settings().withShelfOption("align", "b1", "left").withShelfOption("align", null, "right")
        assertEquals("right", s.shelfAlignment("b1"))
    }

    @Test fun multipleManualRowsCanBeMergedWithoutLosingBooks() {
        fun rows(vararg cuts: Long) = Spines.planks(Spines.groups(volumes(), breaks = cuts.toSet()), 900)
            .map { row -> row.flatMap { it.books }.map { it.id } }
        assertEquals(listOf(listOf(1L, 2L), listOf(3L, 4L, 5L), listOf(6L, 7L, 8L)), rows(3, 6))
        assertEquals(listOf(5, 3), rows(1, 6, 456).map { it.size })
        assertEquals(listOf((1L..8L).toList()), rows())
    }

    @Test fun breakInsideSeriesUsesVolumeOrderEvenWhenLibraryOrderIsReversed() {
        val series = volumes().map { it.copy(series = "Novel", volume = it.id.toInt()) }.reversed()
        val rows = Spines.planks(Spines.groups(series, breaks = setOf(3L, 6L)), 900)
        assertEquals(listOf(2, 3, 3), rows.map { rowStarts(it).size })
        assertEquals((1L..8L).toList(), rows.flatten().flatMap { it.books }.map { it.id })
        assertTrue(rows.flatten().all { it.name == "Novel" })
    }

    @Test fun stackMovesTogetherWhenOneOfItsBooksWasMarked() {
        val group = volumes().map { if (it.id in 3..5) it.copy(pose = "LIE:stack") else it }
        val rows = Spines.planks(Spines.groups(group, breaks = setOf(4L)), 900)
        assertEquals(listOf(2, 6), rows.map { it.flatMap { g -> g.books }.size })
        assertEquals(listOf(3L, 6L, 7L, 8L), rowStarts(rows.last()).map { it.id })
    }

    @Test fun savedStylesRememberZoomAndBoundariesAndReadOlderStyles() {
        val s = Settings(shelfZoom = 65, shelfBreaks = setOf("3", "7"), shelfDecor = "1|6|OWL")
        val restored = ShelfDesign.read(ShelfDesign(s).save("Small"))!!.second.applyTo(Settings())
        assertEquals(s, restored)
        val old = ShelfDesign.read("Classic\nOAK\nIVY\n\n\n95\nfalse\n1|3|OWL")!!.second.applyTo(s)
        assertEquals(100, old.shelfZoom)
        assertEquals(95, old.shelfScale)
        assertEquals(s.shelfBreaks, old.shelfBreaks)
        assertEquals("1|3|OWL", old.shelfDecor)
    }

    @Test fun fourDaylightPhases() {
        assertEquals(List(6) { Daylight.NIGHT } + List(3) { Daylight.DAWN } + List(8) { Daylight.DAY } +
            List(3) { Daylight.DUSK } + List(4) { Daylight.NIGHT }, (0..23).map(Daylight::at))
    }

    @Test fun oneWindowPurchaseIncludesEveryPhaseAndKeepsOldPurchases() {
        val old = setOf(Item.WINDOW_MOON.name, Item.RUG_RED.name)
        val s = Settings(owned = old, placed = old, spent = 100)
        val item = Item.WINDOW_GROVE
        val pets = listOf(Pet(species = "KITSUNE", name = "", joined = 0, mana = 100 + item.price))
        assertEquals(s, Den.buy(s, emptyList(), item))
        val bought = Den.buy(s, pets, item)
        assertEquals(old + item.name, bought.owned)
        assertEquals(setOf(item.name, Item.RUG_RED.name), bought.placed)
        assertEquals(0, Den.sparks(pets, bought.spent))
        assertEquals(bought, Den.buy(bought, pets + pets, item))
    }

    @Test fun everyDefaultObjectHasItsArt() {
        assertEquals(30, Ornament.entries.size)
        for (suffix in listOf("", "@2x")) {
            val hashes = Ornament.entries.map { item ->
                val path = "/shelf/${item.name.lowercase()}$suffix.png"
                requireNotNull(javaClass.getResourceAsStream(path)) { path }.use { it.readBytes().contentHashCode() }
            }
            assertEquals(Ornament.entries.size, hashes.distinct().size)
        }
    }

    @Test fun everyLandscapeHasFourDistinctViewsAtBothResolutions() {
        val scenes = Item.entries.filter { it.landscape }
        assertEquals(4, scenes.size)
        for (item in scenes) for (suffix in listOf("", "@2x")) {
            val hashes = Daylight.entries.map { phase ->
                val path = "/room/${item.name.lowercase()}_${phase.name.lowercase()}$suffix.png"
                requireNotNull(javaClass.getResourceAsStream(path)) { path }.use { it.readBytes().contentHashCode() }
            }
            assertEquals(item.name, 4, hashes.distinct().size)
        }
    }
}
