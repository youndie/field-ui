package io.github.youndie.field.sample

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import io.github.youndie.field.sample.screens.DesktopFormScreen
import io.github.youndie.field.sample.screens.DesktopListScreen
import io.github.youndie.field.sample.screens.DesktopListWords
import io.github.youndie.field.sample.screens.DesktopSettingsScreen
import io.github.youndie.field.sample.screens.Device
import io.github.youndie.field.sample.screens.FormScreen
import io.github.youndie.field.sample.screens.FormWords
import io.github.youndie.field.sample.screens.ListScreen
import io.github.youndie.field.sample.screens.ListWords
import io.github.youndie.field.sample.screens.SettingsScreen
import io.github.youndie.field.sample.screens.SettingsWords
import io.github.youndie.field.theme.FieldMode
import io.github.youndie.field.theme.FieldTheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

/** B-47: the demo screens, built from the public API, against the round-2 screens with the light hidden. */
@OptIn(ExperimentalTestApi::class)
class ScreensTest {
    /** The design's words, verbatim, as only a fixture shows them (research D13). */
    private val russianSettings =
        SettingsWords(
            title = "Настройки",
            theme = "Тема",
            themes = listOf("Светлая", "Тёмная", "Авто"),
            network = "Сеть",
            wifi = "Wi‑Fi",
            bluetooth = "Bluetooth",
            airplane = "Режим полёта",
            notifications = "Уведомления",
            chips = listOf("Вибрация", "Звук", "Баннеры"),
            chipWidths = listOf(108.dp, 72.dp, 104.dp),
            textSize = "Размер текста",
            data = "Данные",
            actions = listOf("Экспорт", "Импорт", "Сброс"),
            sections = listOf("Главная", "Поиск", "Настройки"),
            resetTip = "Вернуть настройки по умолчанию",
        )

    @Test
    fun `the desktop's settings match D1 in both themes`() {
        val results =
            listOf(FieldMode.Dark, FieldMode.Light).map { mode ->
                ScreenParity.compare("ScreenUnlit_D1Settings_$mode", { mainClock.advanceTimeBy(500) }) {
                    FieldTheme(
                        mode,
                    ) { OnGround { DesktopSettingsScreen(words = russianSettings, resetTipShown = true) } }
                }
            }
        results.forEach { println("screen $it") }
        assertKnown(results)
    }

    private val russianList =
        ListWords(
            title = "Устройства",
            filters = listOf("Все", "Рядом", "Мои"),
            devices =
                listOf(
                    Device("Наушники", "Не подключены"),
                    Device("Клавиатура", "Подключена", listOf("Заряд" to "80 %", "Раскладка" to "Русская")),
                    Device("Колонка в гостиной", "Не подключена"),
                    Device("Часы", "Не подключены"),
                    Device("Телевизор", "Не подключён"),
                ),
            disconnect = "Отключить",
            forget = "Забыть",
            sections = listOf("Главная", "Поиск", "Настройки"),
        )

    @Test
    fun `the phone's list matches S2 in both themes`() {
        val results =
            listOf(FieldMode.Dark, FieldMode.Light).map { mode ->
                ScreenParity.compare("ScreenUnlit_S2List_$mode", { mainClock.advanceTimeBy(500) }) {
                    FieldTheme(mode) { OnGround { ListScreen(words = russianList) } }
                }
            }
        results.forEach { println("screen $it") }
        assertKnown(results)
    }

    private val russianForm =
        FormWords(
            title = "Новая сеть",
            name = "Имя сети",
            nameValue = "Дом",
            nameFree = "Имя свободно",
            password = "Пароль",
            passwordValue = "секрет",
            passwordShort = "Не короче 8 символов",
            proxy = "Прокси",
            proxyValue = "192.168.",
            optional = "Необязательно",
            port = "Порт",
            portValue = "8080",
            autoConnect = "Подключаться автоматически",
            band = "Частота",
            bands = listOf("2,4 ГГц", "5 ГГц"),
            cancel = "Отмена",
            save = "Сохранить",
        )

    @Test
    fun `the phone's form matches S3 in both themes`() {
        val results =
            listOf(FieldMode.Dark, FieldMode.Light).map { mode ->
                ScreenParity.compare("ScreenUnlit_S3Form_$mode", {
                    onNodeWithTag("proxy").requestFocus()
                    mainClock.advanceTimeBy(500)
                }) {
                    FieldTheme(mode) { OnGround { FormScreen(words = russianForm) } }
                }
            }
        results.forEach { println("screen $it") }
        assertKnown(results)
    }

    @Test
    fun `the desktop's list matches D2 in both themes`() {
        val words =
            DesktopListWords(
                ListWords(
                    title = "Устройства",
                    filters = listOf("Все", "Рядом", "Мои"),
                    devices =
                        listOf(
                            Device("Наушники", "Не подключены"),
                            Device("Мышь", "Не подключена"),
                            Device(
                                "Клавиатура",
                                "Подключена",
                                listOf("Состояние" to "Подключена", "Заряд" to "80 %", "Раскладка" to "Русская"),
                            ),
                            Device("Колонка в гостиной", "Не подключена"),
                            Device("Часы", "Не подключены"),
                            Device("Телевизор", "Не подключён"),
                            Device("Принтер", "Не подключён"),
                            Device("Геймпад", "Не подключён"),
                        ),
                    disconnect = "Отключить",
                    forget = "Забыть",
                    sections = listOf("Главная", "Поиск", "Настройки"),
                ),
            )
        val results =
            listOf(FieldMode.Dark, FieldMode.Light).map { mode ->
                ScreenParity.compare("ScreenUnlit_D2List_$mode", { mainClock.advanceTimeBy(500) }) {
                    FieldTheme(mode) { OnGround { DesktopListScreen(words = words) } }
                }
            }
        results.forEach { println("screen $it") }
        assertKnown(results)
    }

    @Test
    fun `the desktop's form matches D3 in both themes`() {
        val results =
            listOf(FieldMode.Dark, FieldMode.Light).map { mode ->
                ScreenParity.compare("ScreenUnlit_D3Form_$mode", {
                    onNodeWithTag("proxy").requestFocus()
                    mainClock.advanceTimeBy(500)
                }) {
                    FieldTheme(mode) {
                        OnGround {
                            DesktopFormScreen(words = russianForm, sections = listOf("Главная", "Поиск", "Настройки"))
                        }
                    }
                }
            }
        results.forEach { println("screen $it") }
        assertKnown(results)
    }

    private fun assertKnown(results: List<ScreenParity.Result>) {
        for (r in results) {
            val known = KNOWN[r.stem] ?: 0
            assertTrue(abs(r.pixels - known) <= if (known == 0) 0 else 3, "$r against its measured $known px")
        }
    }

    @Test
    fun `the phone's settings match S1 in both themes`() {
        val results =
            listOf(FieldMode.Dark, FieldMode.Light).map { mode ->
                ScreenParity.compare("ScreenUnlit_S1Settings_$mode", { mainClock.advanceTimeBy(500) }) {
                    FieldTheme(mode) { OnGround { SettingsScreen(words = russianSettings) } }
                }
            }
        results.forEach { println("screen $it") }
        for (r in results) {
            val known = KNOWN[r.stem] ?: 0
            assertTrue(abs(r.pixels - known) <= if (known == 0) 0 else 3, "$r against its measured $known px")
        }
    }

    private companion object {
        /**
         * Pixels apart, measured 2026-11-20 and again 2026-11-21 after the owner's answers (B-55), every one a place
         * where the screens' sheet and the component pages the kit is held to disagree (research X8), the kit keeping
         * its component page's. The screens were not rebuilt on 2026-11-21, so they still carry what the owner called
         * the sheets' mistakes: the section headers now agree (0.08 em, B-67: S1, S3, D1, D3 fell by 920–1420 px),
         * and on S2 and D2 the labels on the selected card are the text colour in the kit and muted on the screen
         * (`color.rules.onAccentFill`, B-64: +543–1233 px). Besides:
         * - the Data buttons' labels at 400 on the screen, the tonal button's 500 on the Actions page;
         * - the navigation bar's icons 2 dp higher on the screen, whose labels' line is 20 where the Navigation page's is 16;
         * - the tabs' labels 1 px left of the screen's segments of 119.33;
         * - on S3 and D3, the fields' values 1 px lower (the screen's `<input>`, the component page's `<span>`), their helpers
         *   57 dp under the field's top where the text field's page puts them at 56, and the empty radio filled with the surface (11 levels, under the threshold);
         * - on the desktop, the rail's items 80 apart from 120 down, where the Navigation page's are 76 apart, which
         *   moves the second and third items and the bar (the screen lays the rail at 116 and draws its plate and line
         *   above it);
         * and, on S2, the last glyph of a word set at the row's end, which Chrome ends at its advance's fraction; on
         * S3, Save disabled, the engine's disabled block (research X6); on D1, the page's cursor over Reset; on D2, the
         * neck that fuses the selected row with the detail panel (the departure recorded by B-26) and the scrollbar's
         * thumb the page draws over a panel with nothing to scroll (the kit shows none while the content fits); on D3,
         * the form's as S3's, and the keyboard's ring the page draws on Cancel while the proxy holds the caret — two
         * focuses, of which the kit shows the field's.
         */
        val KNOWN =
            mapOf(
                "ScreenUnlit_S1Settings_Dark" to 1672,
                "ScreenUnlit_S1Settings_Light" to 1820,
                "ScreenUnlit_S2List_Dark" to 2198,
                "ScreenUnlit_S2List_Light" to 2091,
                "ScreenUnlit_S3Form_Dark" to 3295,
                "ScreenUnlit_S3Form_Light" to 3040,
                "ScreenUnlit_D1Settings_Dark" to 2768,
                "ScreenUnlit_D1Settings_Light" to 2880,
                "ScreenUnlit_D2List_Dark" to 6953,
                "ScreenUnlit_D2List_Light" to 6826,
                "ScreenUnlit_D3Form_Dark" to 5792,
                "ScreenUnlit_D3Form_Light" to 5571,
            )
    }
}
