package io.github.youndie.field.engine

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertTrue

/**
 * B-63: the light keeps its sources' levels while they stand still; once a source moves, lights up or goes dark, the
 * light is the one a fresh light computes from the same sources, byte for byte.
 */
class LightLevelsTest {
    private val still = LightPrim(40.0, 40.0, 120.0, 48.0, 4.0, s = 1.0)

    private fun fresh(
        prims: List<LightPrim>,
        ct: Double,
        medium: FieldMedium,
    ): FieldLight = FieldLight(400.0, 300.0).also { it.fill(prims, ct, medium) }

    @Test
    fun `a light that kept its levels matches a fresh one after every change`() {
        val medium = FieldMedium(400.0, 300.0)
        val kept = FieldLight(400.0, 300.0)
        val steps =
            listOf(
                listOf(still),
                listOf(still),
                listOf(still, LightPrim(220.0, 180.0, 90.0, 40.0, 4.0, p = 0.6)),
                listOf(still.copy(x = 64.0)),
                listOf(still.copy(s = 0.3)),
                emptyList(),
                listOf(still),
            )
        for ((n, prims) in steps.withIndex()) {
            val ct = n * 0.05
            kept.fill(prims, ct, medium)
            val reference = fresh(prims, ct, medium)
            assertContentEquals(reference.alpha, kept.alpha, "step $n")
            assertTrue(kept.lit == reference.lit, "step $n lit")
        }
    }
}
