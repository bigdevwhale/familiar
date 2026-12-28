package app.familiar.domain

import app.familiar.data.Bond
import app.familiar.data.Person
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Where everyone of a cast stands on the wide map of who is who (#172, #161), in dp from its middle. Those the reader
 * moved stay where they were put; the rest find their places between them: the bound draw near to each other, everyone
 * keeps apart from everyone, so families and circles of friends gather by themselves.
 */
object Web {
    class Spot(val x: Float, val y: Float)

    /** How long a bond likes to be, and how near two faces with their names may come: across, and down. */
    private const val LINK = 158.0
    private const val NEAR_X = 112.0
    private const val NEAR_Y = 130.0
    private const val STEPS = 420

    fun places(people: List<Person>, bonds: List<Bond>): Map<Long, Spot> {
        val n = people.size
        if (n == 0) return emptyMap()
        val fixed = BooleanArray(n) { people[it].x != null && people[it].y != null }
        val index = people.withIndex().associate { (i, p) -> p.id to i }
        val links = bonds.mapNotNull { b -> index[b.fromId]?.let { f -> index[b.toId]?.let { t -> min(f, t) to max(f, t) } } }.filter { it.first != it.second }.distinct()
        val x = DoubleArray(n)
        val y = DoubleArray(n)
        val seated = fixed.count { it }
        val cx = if (seated == 0) 0.0 else people.indices.filter { fixed[it] }.sumOf { people[it].x!!.toDouble() } / seated
        val cy = if (seated == 0) 0.0 else people.indices.filter { fixed[it] }.sumOf { people[it].y!!.toDouble() } / seated
        // They start on a widening spiral, always the same one, so the map is the same each time it is opened.
        var k = 0
        for (i in 0 until n) if (fixed[i]) { x[i] = people[i].x!!.toDouble(); y[i] = people[i].y!!.toDouble() } else {
            val a = k * PI * (3 - sqrt(5.0))
            val r = 80 * sqrt(k + 0.5)
            // Someone new to a map already laid out starts beside those they are bound to.
            val kin = links.mapNotNull { (f, t) -> if (f == i && fixed[t]) t else if (t == i && fixed[f]) f else null }
            val ox = if (kin.isEmpty()) cx else kin.sumOf { people[it].x!!.toDouble() } / kin.size
            val oy = if (kin.isEmpty()) cy else kin.sumOf { people[it].y!!.toDouble() } / kin.size
            x[i] = ox + r * cos(a); y[i] = oy + r * sin(a)
            k++
        }
        if (k == 0) return spots(people, x, y)
        val dx = DoubleArray(n)
        val dy = DoubleArray(n)
        for (step in 0 until STEPS) {
            val heat = 60.0 * (1 - step / STEPS.toDouble()) + 1
            dx.fill(0.0); dy.fill(0.0)
            for (i in 0 until n) for (j in i + 1 until n) {
                var ux = x[i] - x[j]
                var uy = y[i] - y[j]
                if (ux == 0.0 && uy == 0.0) { ux = 0.5 + i; uy = 0.5 + j }
                val d = max(sqrt(ux * ux + uy * uy), 1.0)
                // Only those near push each other away: the far ends of a long chain needn't fly apart.
                if (d > LINK * 2.2) continue
                val f = LINK * LINK / d / d * 0.55
                dx[i] += ux * f; dy[i] += uy * f; dx[j] -= ux * f; dy[j] -= uy * f
            }
            for ((i, j) in links) {
                val ux = x[i] - x[j]
                val uy = y[i] - y[j]
                val d = max(sqrt(ux * ux + uy * uy), 1.0)
                val f = d / LINK * 0.5
                dx[i] -= ux * f; dy[i] -= uy * f; dx[j] += ux * f; dy[j] += uy * f
            }
            for (i in 0 until n) if (!fixed[i]) {
                // A gentle pull to the middle; stronger from the sides, so the map comes out taller than wide, as the screen is.
                dx[i] -= (x[i] - cx) * 0.20
                dy[i] -= (y[i] - cy) * 0.09
                val d = max(sqrt(dx[i] * dx[i] + dy[i] * dy[i]), 1e-6)
                val go = min(d, heat) / d
                x[i] += dx[i] * go; y[i] += dy[i] * go
            }
        }
        // Last, whoever still stands on another's toes steps aside.
        for (round in 0 until 200) {
            var moved = false
            for (i in 0 until n) for (j in i + 1 until n) {
                if (fixed[i] && fixed[j]) continue
                val ox = NEAR_X - kotlin.math.abs(x[i] - x[j])
                val oy = NEAR_Y - kotlin.math.abs(y[i] - y[j])
                if (ox <= 0.5 || oy <= 0.5) continue
                moved = true
                val share = if (fixed[i] || fixed[j]) 1.0 else 0.5
                if (ox < oy) {
                    val s = if (x[i] >= x[j]) ox else -ox
                    if (!fixed[i]) x[i] += s * share; if (!fixed[j]) x[j] -= s * share
                } else {
                    val s = if (y[i] >= y[j]) oy else -oy
                    if (!fixed[i]) y[i] += s * share; if (!fixed[j]) y[j] -= s * share
                }
            }
            if (!moved) break
        }
        return spots(people, x, y)
    }

    private fun spots(people: List<Person>, x: DoubleArray, y: DoubleArray) =
        people.indices.associate { people[it].id to Spot(x[it].toFloat(), y[it].toFloat()) }
}
