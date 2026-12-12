package io.github.youndie.field

import java.io.File

/**
 * B-119: how many pixels a rendered state may move by on a host other than the Mac its references, goldens and
 * measured counts were taken on (research D7), named by the host it is for. The owner's choice of 2026-12-12, as
 * mutant-ui's B-74: exact on this Mac, a measured allowance on the CI.
 *
 * GitHub's `macos-latest` is macOS 26, and its rasteriser antialiases glyph edges otherwise than macOS 27's: 281 of
 * the 475 states with text render a few to a few hundred pixels differently there, with no row moved. The allowance of
 * a state is the number of pixels that differ at all between the two hosts' renders of it from one commit
 * (`scripts/HostAllowance.java`, `snapshots/host/macos-26.tsv`): a count on macOS 26 can be that far from the count
 * here and no further, as no other pixel changed. A state that renders identically, or a host that is not macOS 26,
 * gets 0, so every check on this Mac stays as exact as it was.
 */
internal object HostAllowance {
    /** The table this host reads, or `null` where every allowance is 0. */
    val host: String? = hostTable(System.getProperty("os.name"), System.getProperty("os.version"))

    private val table: Map<String, Int> by lazy { host?.let { readHostTable(File(DIR, "$it.tsv")) } ?: emptyMap() }

    /** The pixels [stem] may move by on this host: 0 here, its measured count on macOS 26. */
    fun pixels(stem: String): Int = table[stem] ?: 0

    /**
     * [measured] within [tolerance] of [known] — 3 px of a measured count, none of a 0, as every check here holds
     * them — widened by the host's allowance for [stem].
     */
    fun near(
        stem: String,
        measured: Int,
        known: Int,
        tolerance: Int = if (known == 0) 0 else 3,
    ): Boolean = kotlin.math.abs(measured - known) <= tolerance + pixels(stem)

    private const val DIR = "src/desktopTest/snapshots/host"
}

/** The allowance table for an OS and its version: `macos-26` on macOS 26 alone. */
internal fun hostTable(
    os: String?,
    version: String?,
): String? = if (os?.startsWith("Mac") == true && version?.substringBefore('.') == "26") "macos-26" else null

/** A table's `stem<TAB>pixels` lines; `#` starts a comment. */
internal fun readHostTable(file: File): Map<String, Int> =
    file
        .readLines()
        .filter { it.isNotBlank() && !it.startsWith("#") }
        .associate { line -> line.split('\t').let { (stem, px) -> stem to px.toInt() } }
