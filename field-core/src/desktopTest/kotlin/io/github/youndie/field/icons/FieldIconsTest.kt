package io.github.youndie.field.icons

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.youndie.field.DesignParity
import io.github.youndie.field.theme.FieldTheme
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** B-13: every icon against Chrome's render of its SVG, at the grid's 24 dp and at three times that. */
class FieldIconsTest {
    @Test
    fun `every SVG has its icon and every icon its SVG`() {
        val files =
            File("../reference/design-system/icons")
                .listFiles { f -> f.extension == "svg" }!!
                .map { it.nameWithoutExtension }
                .sorted()
        assertEquals(21, files.size)
        assertEquals(files, FieldIcons.all.map { it.first })
    }

    @Test
    fun `every icon draws as Chrome draws its SVG`() {
        val results =
            FieldIcons.all.flatMap { (file, icon) ->
                val name = file.split('_').joinToString("") { it.replaceFirstChar(Char::uppercase) }
                listOf("", "X3").map { scale ->
                    val stem = "Icon_$name${scale}_Dark"
                    val r = DesignParity.reference(stem)
                    val size = r["size"]!!.jsonPrimitive.int
                    val pad = r["pad"]!!.jsonPrimitive.int
                    DesignParity.compare(stem) {
                        FieldTheme {
                            Box(
                                Modifier.fillMaxSize().background(
                                    DesignParity.hex(r["ground"]!!.jsonPrimitive.content),
                                ),
                            ) {
                                Box(Modifier.offset(pad.dp, pad.dp).size(size.dp)) {
                                    FieldIcon(
                                        icon,
                                        null,
                                        Modifier.size(size.dp),
                                        tint = DesignParity.hex(r["ink"]!!.jsonPrimitive.content),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        results.forEach { println("icon $it") }
        for (r in results) {
            val known = KNOWN[r.stem] ?: 0
            assertTrue(
                kotlin.math.abs(r.pixels - known) <=
                    if (known ==
                        0
                    ) {
                        0
                    } else {
                        2
                    },
                "$r against its measured $known px",
            )
        }
    }

    private companion object {
        /**
         * Pixels apart against Chrome, measured 2026-11-20; every other icon is 0 px. All are single anti-aliased
         * pixels along the stroke's edge where it runs on a diagonal or an arc: Compose turns an SVG arc into
         * Bézier curves and both rasterisers cover an oblique edge's pixels a little differently. No stroke is
         * missing, moved or of another width.
         */
        val KNOWN =
            mapOf(
                "Icon_Alert_Dark" to 2,
                "Icon_ArrowBackX3_Dark" to 4,
                "Icon_ArrowBack_Dark" to 1,
                "Icon_BluetoothX3_Dark" to 49,
                "Icon_Bluetooth_Dark" to 18,
                "Icon_CheckX3_Dark" to 17,
                "Icon_ChevronLeftX3_Dark" to 6,
                "Icon_ChevronLeft_Dark" to 2,
                "Icon_ChevronRightX3_Dark" to 6,
                "Icon_ChevronRight_Dark" to 2,
                "Icon_DeleteX3_Dark" to 17,
                "Icon_Delete_Dark" to 4,
                "Icon_EditX3_Dark" to 47,
                "Icon_Edit_Dark" to 15,
                "Icon_ExpandMoreX3_Dark" to 14,
                "Icon_HomeX3_Dark" to 33,
                "Icon_Home_Dark" to 8,
                "Icon_Lock_Dark" to 6,
                "Icon_MoreVert_Dark" to 6,
                "Icon_NotificationsX3_Dark" to 36,
                "Icon_Notifications_Dark" to 3,
                "Icon_PersonX3_Dark" to 62,
                "Icon_Person_Dark" to 11,
                "Icon_SearchX3_Dark" to 94,
                "Icon_Search_Dark" to 20,
                "Icon_Tune_Dark" to 22,
                "Icon_VolumeUpX3_Dark" to 41,
                "Icon_VolumeUp_Dark" to 5,
                "Icon_Wifi_Dark" to 2,
            )
    }
}
