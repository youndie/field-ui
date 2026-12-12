package io.github.youndie.field.sample

import java.io.File

/**
 * B-119: the screens' allowance on the CI's macOS 26, read from field-core's table, as field-core's own
 * `HostAllowance` reads it (there the reasoning is written down). 0 on every other host, this Mac included.
 */
internal object HostAllowance {
    private val table: Map<String, Int> by lazy {
        val os = System.getProperty("os.name")
        val version = System.getProperty("os.version")
        if (os?.startsWith("Mac") != true || version?.substringBefore('.') != "26") {
            emptyMap()
        } else {
            File("../field-core/src/desktopTest/snapshots/host/macos-26.tsv")
                .readLines()
                .filter { it.isNotBlank() && !it.startsWith("#") }
                .associate { line -> line.split('\t').let { (stem, px) -> stem to px.toInt() } }
        }
    }

    /**
     * [measured] within [tolerance] of [known] — 3 px of a measured count, none of a 0, as every check here holds
     * them — widened by the host's allowance for [stem].
     */
    fun near(
        stem: String,
        measured: Int,
        known: Int,
        tolerance: Int = if (known == 0) 0 else 3,
    ): Boolean = kotlin.math.abs(measured - known) <= tolerance + (table[stem] ?: 0)
}
