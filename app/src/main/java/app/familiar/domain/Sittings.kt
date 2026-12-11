package app.familiar.domain

import app.familiar.data.Reading
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** Fixing the chronicle (#116). */
object Sittings {
    /** The sitting on [day], at the same time of day; its pages and mana stay as they were. */
    fun moved(r: Reading, day: LocalDate, zone: ZoneId = ZoneId.systemDefault()): Reading {
        val was = Instant.ofEpochMilli(r.end).atZone(zone)
        val shift = ChronoUnit.DAYS.between(was.toLocalDate(), day)
        fun move(ms: Long) = Instant.ofEpochMilli(ms).atZone(zone).plusDays(shift).toInstant().toEpochMilli()
        return r.copy(start = move(r.start), end = move(r.end))
    }
}
