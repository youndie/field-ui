package io.github.youndie.field.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * B-63: where the medium says it is quiet, `med` reads exactly 0 at every point of the box, so a shape there keeps its
 * still contour; and the medium is not quiet everywhere, or the check would hold nothing.
 */
class MediumQuietTest {
    @Test
    fun `a quiet box reads exactly zero everywhere`() {
        val medium = FieldMedium(400.0, 800.0)
        medium.wave(60.0, 90.0, 0.0)
        medium.wave(330.0, 610.0, 40.0)
        var quiet = 0
        var loud = 0
        for (t in listOf(30.0, 120.0, 260.0)) {
            medium.fill(t)
            var y = -12.0
            while (y < 800.0) {
                var x = -12.0
                while (x < 400.0) {
                    val (w, h) = 37.0 to 23.0
                    if (medium.quiet(x, y, x + w, y + h)) {
                        quiet++
                        var py = y
                        while (py <= y + h) {
                            var px = x
                            while (px <= x + w) {
                                // The message is built only for a point that fails: built for each of the
                                // millions of points, it took the browser's run to Mocha's 30 s (B-118). Only +0.0
                                // has these bits, so the check is assertEquals(0.0, v)'s, which tells -0.0 apart.
                                val v = medium.med(px, py)
                                if (v.toRawBits() != 0L) assertEquals(0.0, v, "at ($px, $py) in a quiet box at t $t")
                                px += 0.5
                            }
                            py += 0.5
                        }
                    } else {
                        loud++
                    }
                    x += 9.0
                }
                y += 9.0
            }
        }
        assertTrue(quiet > 100 && loud > 100, "quiet $quiet, not quiet $loud")
    }

    @Test
    fun `nothing waving is quiet`() {
        val medium = FieldMedium(100.0, 100.0)
        assertTrue(medium.quiet(0.0, 0.0, 100.0, 100.0))
    }
}
