package io.github.youndie.field.engine

import io.github.youndie.field.engine.goldens.FAB_GOLDENS
import io.github.youndie.field.engine.goldens.NECK_GOLDENS
import io.github.youndie.field.engine.goldens.SCENE_THEME_DARK
import io.github.youndie.field.engine.goldens.SWIPE_GOLDENS
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * B-12: the containers' scenes against what the swipe and FAB prototypes' own `scene` builds
 * (`scripts/engine-goldens.mjs`), on every target the module tests on.
 */
class ContainerGoldenTest {
    // The goldens are drawn in the dark theme's cyan paints, which `SCENE_THEME_DARK` holds.
    private val paints = SCENE_THEME_DARK.let { Paints(fill = it[1], edge = it[2], accent = it[4], accentDim = it[5]) }

    private fun same(
        what: String,
        expected: Double?,
        actual: Double?,
    ) {
        if (expected == null && actual == null) return
        if (expected == null || actual == null) fail("$what: expected $expected, was $actual")
        if (abs(expected - actual) > 1e-9) fail("$what: expected $expected, was $actual")
    }

    private fun same(
        what: String,
        expected: Rgb?,
        actual: Rgb?,
    ) {
        if (expected == null && actual == null) return
        if (expected == null || actual == null) fail("$what: expected $expected, was $actual")
        same("$what.r", expected.r, actual.r)
        same("$what.g", expected.g, actual.g)
        same("$what.b", expected.b, actual.b)
    }

    private fun same(
        tag: String,
        expected: List<FieldPrim>,
        actual: List<FieldPrim>,
    ) {
        assertEquals(expected.map { it.k }, actual.map { it.k }, "$tag: kinds")
        expected.zip(actual).forEachIndexed { i, (e, a) ->
            val w = "$tag, prim $i (${e.k})"
            if (e.k != "neck") {
                same("$w x", e.x, a.x)
                same("$w y", e.y, a.y)
                same("$w w", e.w, a.w)
                same("$w h", e.h, a.h)
                same("$w r", e.r, a.r)
            }
            same("$w s", e.s, a.s)
            same("$w p", e.p, a.p)
            same("$w e", e.e, a.e)
            same("$w al", e.al, a.al)
            same("$w lr", e.lr, a.lr)
            same("$w it", e.it, a.it)
            same("$w ib", e.ib, a.ib)
            same("$w xl", e.xl, a.xl)
            same("$w xr", e.xr, a.xr)
            same("$w y0", e.y0, a.y0)
            same("$w y1", e.y1, a.y1)
            same("$w f", e.f, a.f)
            same("$w col", e.col, a.col)
            same("$w ecol", e.ecol, a.ecol)
            assertEquals(e.z, a.z, "$w z")
        }
    }

    @Test
    fun `a list panel's rows and gaps and necks are the swipe prototype's`() {
        assertEquals(24, SWIPE_GOLDENS.size)
        var necks = 0
        for (g in SWIPE_GOLDENS) {
            val rows =
                List(5) { i ->
                    when {
                        i == 1 -> SwipeRow(dx = g.dx)
                        i == 2 && g.gone != null -> SwipeRow(on = false, gone = g.gone)
                        i == 2 && g.born != null -> SwipeRow(born = g.born)
                        else -> SwipeRow()
                    }
                }
            val prims = swipeList(rows, g.fx, 16.0, 358.0, 56.0, 64.0, paints, g.reducedMotion)
            same(
                "dx ${g.dx} fx ${g.fx} gone ${g.gone} born ${g.born}${if (g.reducedMotion) " reduced" else ""}",
                g.prims,
                prims,
            )
            necks += g.prims.count { it.k == "neck" }
            if (g.reducedMotion) assertTrue(prims.none { it.k == "neck" }, "no neck under reduced motion")
        }
        assertTrue(necks >= 6, "the goldens hold necks: $necks")
    }

    @Test
    fun `the neck narrows by the token rule and breaks at 75 percent of the gap`() {
        assertEquals(358.0, neckWidth(358.0, 0.0))
        assertEquals(0.0, neckWidth(358.0, 12.0 * 0.75))
        assertEquals(0.0, neckWidth(358.0, 12.0))
        assertTrue(neckWidth(358.0, 4.0) in 100.0..200.0)
    }

    @Test
    fun `the FAB grows into a sheet as the FAB prototype grows it`() {
        assertEquals(34, FAB_GOLDENS.size)
        for (reduced in listOf(false, true)) {
            val tw = FieldTween(0.0)
            tw.at(0.0, 280.0, 0.0, reduced, keep = true)
            for (g in FAB_GOLDENS.filter { it.reducedMotion == reduced }) {
                val m = tw.at(1.0, if (reduced) 150.0 else 280.0, g.t, reduced, keep = true)
                same("t ${g.t} m", g.m, m)
                val prims = fabMorph(m, 318.0, 520.0, 344.0, 390.0, 600.0, 0.0, paints, reduced)
                same("t ${g.t}${if (reduced) " reduced" else ""}", g.prims, prims)
            }
        }
    }

    @Test
    fun `the sheet's handle stands at the sheet's centre whatever its width`() {
        for (reduced in listOf(false, true)) {
            for (width in listOf(390.0, 600.0, 320.0)) {
                for (m in listOf(0.8, 1.0)) {
                    val handle = fabMorph(m, width - 72, 520.0, 344.0, width, 600.0, 0.0, paints, reduced).last()
                    assertEquals("l", handle.k)
                    val what = "$width wide, m $m${if (reduced) " reduced" else ""}: the handle's centre"
                    same(what, width / 2, handle.x + handle.w / 2)
                }
            }
        }
        // The prototype's own constant, on its own 390-wide screen.
        same("at 390", 179.0, fabMorph(1.0, 318.0, 520.0, 344.0, 390.0, 600.0, 0.0, paints, false).last().x)
    }

    @Test
    fun `the fill turns from accent to surface over the last 40 percent`() {
        val at = { m: Double -> fabMorph(m, 318.0, 520.0, 344.0, 390.0, 600.0, 0.0, paints, false).first().col!! }
        assertEquals(paints.accentDim, at(0.5), "accent fill before the tail")
        assertEquals(paints.fill, at(1.0), "the surface at the end")
        assertEquals(paints.accentDim, at(0.6), "the tail starts at 60 %")
    }

    @Test
    fun `the neck's path is the engine's`() {
        for (g in NECK_GOLDENS) {
            val tokens = g.path.split(' ')
            val ours =
                neckCommands(g.xl, g.xr, g.y0, g.y1, g.f).flatMap {
                    listOf(it.op.toString()) +
                        it.values.map(Double::toString)
                }
            assertEquals(tokens.size, ours.size, "commands of ${g.path}")
            tokens.zip(ours).forEach { (t, o) ->
                val n = t.toDoubleOrNull()
                if (n == null) assertEquals(t, o) else same(g.path, n, o.toDouble())
            }
        }
    }
}
