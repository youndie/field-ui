package io.github.youndie.field

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** B-119: the allowance is named by the macOS version it is for, read from its table, and widens a check by no more. */
class HostAllowanceTest {
    @Test
    fun `only macOS 26 reads a table, every other host is held exactly`() {
        assertEquals("macos-26", hostTable("Mac OS X", "26.7.2"))
        assertNull(hostTable("Mac OS X", "27.0.1"))
        assertNull(hostTable("Mac OS X", "28.0"))
        assertNull(hostTable("Mac OS X", "15.6"))
        assertNull(hostTable("Linux", "26.1"))
        assertNull(hostTable("Mac OS X", null))
    }

    @Test
    fun `the table names states that exist, each with a positive count`() {
        val table = readHostTable(File("src/desktopTest/snapshots/host/macos-26.tsv"))
        assertTrue(table.size > 200, "${table.size} states")
        assertTrue(table.values.all { it > 0 })
        assertEquals(5, table["FieldBadge_OnIcon_Dark"], "the badge on an icon, 5 px on the CI's first run")
        assertFalse(table.keys.any { it.startsWith("Icon_") }, "the icons render alike on both hosts")
    }

    @Test
    fun `this Mac reads no allowance`() {
        if (hostTable(System.getProperty("os.name"), System.getProperty("os.version")) == null) {
            assertEquals(0, HostAllowance.pixels("FieldDialog_Rest_Light"))
            assertFalse(HostAllowance.near("FieldDialog_Rest_Light", measured = 10, known = 0, tolerance = 0))
        }
    }
}
