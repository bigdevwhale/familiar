package app.familiar.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import app.familiar.MainActivity
import app.familiar.R
import app.familiar.container
import app.familiar.data.Quote
import app.familiar.domain.Genre
import app.familiar.domain.OwnGenre
import app.familiar.localized
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate

/** A line from the album of quotes on the home screen, another one each day (#168). A tap opens the app at the album. */
class QuoteWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try { refresh(context) } finally { pending.finish() }
        }
    }

    /** Resized: the card is painted and the letters sized again. */
    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: android.os.Bundle) {
        onUpdate(context, manager, intArrayOf(id))
    }

    companion object {
        /**
         * The line of [day]: one of the favourites, or of all the quotes while none is starred. Each day draws its own;
         * a line copied out or starred during the day seldom changes the one already on the screen.
         */
        fun of(quotes: List<Quote>, day: LocalDate): Quote? {
            val lines = quotes.filter { !it.note && it.text.isNotBlank() }
            val pool = lines.filter { it.fav }.ifEmpty { lines }
            // Every line draws a number for the day, and the smallest wins: a new one can only win or lose, not shuffle the rest.
            fun drawn(d: LocalDate) = pool.sortedBy { kotlin.random.Random(it.id * 7_919 + d.toEpochDay() * 104_729).nextInt() }
            val today = drawn(day)
            // Not yesterday's again, while there is another.
            return if (today.size > 1 && today.first() == drawn(day.minusDays(1)).first()) today[1] else today.firstOrNull()
        }

        suspend fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, QuoteWidget::class.java))
            if (ids.isEmpty()) return
            val dao = context.container.db.dao()
            val quote = of(dao.quotes(), LocalDate.now())
            val book = quote?.let { q -> dao.books().firstOrNull { it.id == q.bookId } }
            val l = context.localized()
            val dp = context.resources.displayMetrics.density
            val open = PendingIntent.getActivity(
                context, 5002,
                Intent(context, MainActivity::class.java).putExtra(MainActivity.OPEN, MainActivity.QUOTES).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            // Each at its own size: one may be wide and another narrow.
            ids.forEach { id ->
                val opts = manager.getAppWidgetOptions(id)
                fun size(key: String, or: Int) = opts.getInt(key, or).takeIf { it > 0 } ?: or
                val w = size(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)
                val h = size(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)
                manager.updateAppWidget(id, views(context, l, quote, book, w, h, dp).apply { setOnClickPendingIntent(R.id.root, open) })
            }
        }

        /** The largest letters, 24 dp down to 11, that fit [line] into [w]×[h] dp with no word broken; and how many rows of them there is room for. */
        private fun letters(line: String, w: Int, h: Int): Pair<Float, Int> {
            // Measured ten times larger, so that the rounding of small letters doesn't add up.
            val paint = android.text.TextPaint().apply { typeface = android.graphics.Typeface.create(android.graphics.Typeface.SERIF, android.graphics.Typeface.ITALIC) }
            var size = 24
            while (true) {
                paint.textSize = size * 10f
                val laid = android.text.StaticLayout.Builder.obtain(line, 0, line.length, paint, w.coerceAtLeast(40) * 10).setLineSpacing(0f, 1.1f).build()
                val row = laid.height / 10f / laid.lineCount
                val whole = line.split(Regex("\\s+")).all { paint.measureText(it) <= w * 10 }
                if (size == 11 || whole && laid.height / 10f <= h) return size.toFloat() to (h / row).toInt().coerceIn(1, 30)
                size--
            }
        }

        internal fun views(context: Context, l: Context, quote: Quote?, book: app.familiar.data.Book?, w: Int, h: Int, dp: Float): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_quote)
            val tint = book?.let { (OwnGenre.of(it)?.argb ?: Genre.of(it.genre).argb).toInt() } ?: 0xFF6B5CA5.toInt()
            views.setImageViewBitmap(R.id.card, ReadingWidget.card((w * dp).toInt().coerceIn(200, 1400), (h * dp).toInt().coerceIn(120, 1400), tint, 22 * dp))
            val text = quote?.text?.trim() ?: l.getString(R.string.wq_none)
            val line = if (quote == null || text.first() in "«“\"") text else "«$text»"
            views.setTextViewText(R.id.quote, line)
            // Letters as large as the line lets them be in this widget; a long one gets small letters, and dots at the end if it must.
            val (size, rows) = letters(line, w - 36, h - 54)
            views.setTextViewTextSize(R.id.quote, android.util.TypedValue.COMPLEX_UNIT_DIP, size)
            views.setInt(R.id.quote, "setMaxLines", rows)
            val from = listOfNotNull(book?.title, book?.author?.takeIf { it.isNotBlank() }).joinToString(" · ")
            views.setTextViewText(R.id.source, from)
            views.setViewVisibility(R.id.source, if (from.isBlank()) android.view.View.GONE else android.view.View.VISIBLE)
            return views
        }
    }
}
