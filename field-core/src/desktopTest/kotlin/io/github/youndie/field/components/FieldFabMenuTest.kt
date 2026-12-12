package io.github.youndie.field.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import io.github.youndie.field.DesignParity
import io.github.youndie.field.HostAllowance
import io.github.youndie.field.icons.FieldIcons
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import kotlin.test.Test
import kotlin.test.assertTrue

/** B-20: the extended FAB and the FAB menu in every state the Actions page draws, reached for real. */
@OptIn(ExperimentalTestApi::class)
class FieldFabMenuTest {
    private val items =
        listOf(
            FieldFabMenuItem("Заметка", FieldIcons.Edit) {},
            FieldFabMenuItem("Поиск", FieldIcons.Search) {},
            FieldFabMenuItem("Напоминание", FieldIcons.Notifications) {},
        )

    @Test
    fun `every state matches the Actions page in both themes`() {
        val ext =
            listOf("Rest", "Hover", "Focus", "Pressed", "Disabled", "Half", "Collapsed").map {
                "FieldExtendedFab" to
                    it
            }
        val menu = listOf("Closed", "Open", "Pressed").map { "FieldFabMenu" to it }
        val results =
            (ext + menu).flatMap { (kind, state) ->
                listOf(FieldMode.Dark, FieldMode.Light).map { mode ->
                    DesignParity.compareActing("${kind}_${state}_$mode", {
                        when {
                            kind == "FieldFabMenu" && state == "Pressed" -> {
                                onNodeWithText(
                                    "Поиск",
                                ).performTouchInput { down(center) }
                            }

                            state == "Pressed" -> {
                                onNodeWithTag("x").performTouchInput { down(center) }
                            }

                            state == "Hover" -> {
                                onNodeWithTag("x").performMouseInput { moveTo(center) }
                            }

                            state == "Focus" -> {
                                onRoot().performKeyInput { pressKey(Key.Tab) }
                            }
                        }
                        mainClock.advanceTimeBy(400)
                        waitForIdle()
                    }) {
                        FieldTheme(mode) {
                            Box(Modifier.fillMaxSize().background(FieldTheme.colors.ground)) {
                                if (kind == "FieldExtendedFab") {
                                    val e =
                                        when (state) {
                                            "Half" -> 0.5f
                                            "Collapsed" -> 0f
                                            else -> 1f
                                        }
                                    ExtendedFab(
                                        "Создать",
                                        FieldIcons.Add,
                                        {},
                                        Modifier.offset(8.dp, 8.dp).testTag("x"),
                                        e,
                                        state != "Disabled",
                                        null,
                                    )
                                } else {
                                    Box(Modifier.size(176.dp, 232.dp)) {
                                        FieldFabMenu(state != "Closed", {}, items, Modifier.align(Alignment.BottomEnd))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        results.forEach { println("fab $it") }
        for (r in results) {
            val known = KNOWN[r.stem] ?: 0
            assertTrue(HostAllowance.near(r.stem, r.pixels, known), "$r against its measured $known px")
        }
    }

    private companion object {
        /**
         * Pixels apart, measured 2026-11-20 (the extended FAB 2026-11-21):
         *
         * - the extended FAB (200–605 px; 165–168 half collapsed), re-measured 2026-11-21 against the page of that day
         *   (B-55), which now draws the capsule as wide as its label, 16 + 24 + 8 + label + 16 (components.json
         *   `extended-fab`), as the kit does: the capsule's rounded ends, traced on the page as a polyline (research
         *   §1.13), and its right end a pixel apart where the label's measured width rounds; hovered adds the page's
         *   cursor, focused the ring's ends, disabled the X6 block;
         * - collapsed and the closed menu (103–108 px): the circle's rim, which the page traces as a polyline
         *   (research §1.13), and the plus's anti-aliasing;
         * - the open menu (189–380 px): the capsules' rounded ends and the circle, the same, and the icons.
         */
        val KNOWN =
            mapOf(
                "FieldExtendedFab_Rest_Dark" to 222,
                "FieldExtendedFab_Rest_Light" to 224,
                "FieldExtendedFab_Hover_Dark" to 374,
                "FieldExtendedFab_Hover_Light" to 376,
                "FieldExtendedFab_Focus_Dark" to 600,
                "FieldExtendedFab_Focus_Light" to 603,
                "FieldExtendedFab_Pressed_Dark" to 200,
                "FieldExtendedFab_Pressed_Light" to 201,
                "FieldExtendedFab_Disabled_Dark" to 605,
                "FieldExtendedFab_Disabled_Light" to 455,
                "FieldExtendedFab_Half_Dark" to 165,
                "FieldExtendedFab_Half_Light" to 168,
                "FieldExtendedFab_Collapsed_Dark" to 103,
                "FieldExtendedFab_Collapsed_Light" to 108,
                "FieldFabMenu_Closed_Dark" to 103,
                "FieldFabMenu_Closed_Light" to 108,
                "FieldFabMenu_Open_Dark" to 189,
                "FieldFabMenu_Open_Light" to 326,
                "FieldFabMenu_Pressed_Dark" to 278,
                "FieldFabMenu_Pressed_Light" to 380,
            )
    }
}
