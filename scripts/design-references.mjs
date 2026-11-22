#!/usr/bin/env node
// B-04: render the pixel references in headless Chrome (research D2).
//
//   node scripts/design-references.mjs [--check] [--chrome <binary>]
//   node scripts/design-references.mjs --manifest      no Chrome: the gate's check that nothing moved
//   node scripts/design-references.mjs --page R4-Actions [--theme light] [--unlit]   one artboard into build/references/, to look at
//   node scripts/design-references.mjs --boxes R2-Principles   every shape and text of an artboard with its box, to find a crop
//
// Three kinds of reference:
//
// - Text probes: one line of each type role of tokens.json in the bundled Roboto, on the dark ground, at a
//   whole-pixel origin — what is left between Chrome's text and Compose's when nothing else differs.
// - Box probes: the static sheets' block — a fill inside a 1.5 dp edge, radius 2 — in SVG as the sheets draw
//   it, at a whole and a fractional origin.
// - Screens: the six screens of round 2, whole, in the dark and the light theme (cyan), each also rendered with
//   its light layers hidden (the SVG mask and every drop-shadow), and the count of pixels the light changes
//   recorded: what research §1.4 X1–X3 can move at most.
//
// Component crops are added by the items that build each component, with the same machinery.
//
// The pages run with the vendored support.js from disk. Their Google Fonts stylesheet is answered over the
// DevTools Fetch domain with @font-face rules for the repository's own Roboto (B-02), so a reference and a
// fixture draw the same faces. Theme and accent are the pages' own `data-theme` and `data-accent` attributes on
// their `.fu` root, which their CSS reads. Device scale 1: 1 CSS px = 1 dp = 1 px. The PNGs go to
// field-core/src/desktopTest/snapshots/design. --check renders again and fails if a PNG moved by more than the
// renderer's own noise. Node 24 has WebSocket, so the DevTools protocol needs no dependency.

import { spawn } from 'node:child_process';
import { createHash } from 'node:crypto';
import { existsSync, mkdirSync, mkdtempSync, readdirSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join, resolve } from 'node:path';
import { setTimeout as sleep } from 'node:timers/promises';
import { pathToFileURL } from 'node:url';
import { inflateSync } from 'node:zlib';

const ROOT = resolve(import.meta.dirname, '..');
const CANVAS = join(ROOT, 'reference/design-system/canvas');
const FONTS = join(ROOT, 'field-core/src/commonMain/composeResources/font');
const OUT = join(ROOT, 'field-core/src/desktopTest/snapshots/design');
const BOARDS = JSON.parse(readFileSync(join(CANVAS, 'canvas.json'), 'utf8')).boards;

const THEMES = { Dark: 'dark', Light: 'light' };
const GROUND = { Dark: '#0B1014', Light: '#EEF0F2' };
const TEXT = { Dark: '#ECEFF1', Light: '#1A2024' };
// tokens.json `typography.roles`, each with words from the design's screens.
const ROLES = [
  ['Display', 36, 44, 300, 0, false, 'Настройки'],
  ['Headline', 30, 40, 300, 0, false, 'Устройства'],
  ['Title', 20, 28, 400, 0, false, 'Название раздела'],
  ['Body', 16, 24, 400, 0, false, 'Колонка в гостиной'],
  ['Label', 14, 20, 500, 0, false, 'Не подключена'],
  ['Tab', 13, 20, 500, 0.06, true, 'Рядом'],
  ['Section', 12, 16, 700, 0.08, true, 'Сеть'],
].map(([role, size, line, weight, tracking, caps, text]) => ({ role, size, line, weight, tracking, caps, text }));
const SCREENS = [
  ['S1Settings', 'R2-S1-Settings.dc.html'], ['S2List', 'R2-S2-List.dc.html'], ['S3Form', 'R2-S3-Form.dc.html'],
  ['D1Settings', 'R2-D1-Settings.dc.html'], ['D2List', 'R2-D2-List.dc.html'], ['D3Form', 'R2-D3-Form.dc.html'],
];
// B-10: the primitives as the Principles page draws them, cropped 8 px around each shape, the light hidden.
// Each crop records where its shapes stand in it, for the fixture to stand them the same way.
const PRIMITIVES = [
  ['Block', 68, 174, 136, 64, [['n', 76, 182, 120, 48, 2]]],
  ['Source', 268, 174, 136, 64, [['n-selected', 276, 182, 120, 48, 2]]],
  ['Disabled', 1068, 174, 136, 64, [['x', 1076, 182, 120, 48, 2]]],
  ['Line', 45, 428, 116, 16, [['a', 53, 435, 100, 2, 1]]],
  ['Rect', 179, 404, 116, 64, [['n', 187, 412, 100, 48, 2]]],
  ['Capsule', 313, 408, 116, 56, [['n', 321, 416, 99.99, 40, 20]]],
  ['Circle', 475, 406, 60, 60, [['n', 483, 414, 44, 44, 22]]],
  ['SwitchOff', 650, 647, 60, 38, [['n', 658, 655, 44, 22, 2], ['a-off', 658, 655, 22, 22, 2]]],
  ['SwitchOn', 714, 647, 60, 38, [['n', 722, 655, 44, 22, 2], ['a-on', 744, 655, 22, 22, 2]]],
].map(([name, x, y, w, h, shapes]) => ({ name, crop: { x, y, w, h }, shapes: shapes.map(([kind, sx, sy, sw, sh, r]) => ({ kind, x: sx - x, y: sy - y, w: sw, h: sh, r })) }));
// B-13: every icon of reference/design-system/icons/, inline in the dark theme's text colour on its ground, at the
// grid's 24 px and at three times that, 4 px of ground (12 at ×3) around it.
const ICON_FILES = readdirSync(join(ROOT, 'reference/design-system/icons')).filter((f) => f.endsWith('.svg')).sort();
const iconName = (f) => f.replace('.svg', '').split('_').map((s) => s[0].toUpperCase() + s.slice(1)).join('');
// B-15: the Buttons section of the Actions page, one cell per style and state, 8 px around the shape (the focus
// ring reaches 5 px out), the light hidden. Hover and loading are not cropped: the page draws a pointer over the
// first and a dashed outline of the breath's reach around the second, both drawing aids, not the button.
const BUTTON_ROWS = [['Filled', 160, 132], ['Tonal', 228, 132], ['Outlined', 296, 132], ['Text', 364, 132], ['Icon', 432, 44]];
const BUTTON_STATES = [['Rest', 232], ['Focus', 576], ['Pressed', 748], ['Disabled', 920]];
export const REFERENCES = [
  ...ROLES.map((p) => ({ stem: `Text_${p.role}_Dark`, text: p, theme: 'Dark' })),
  ...[['Whole', 0], ['Half', 0.5]].flatMap(([name, off]) => Object.keys(THEMES).map((theme) => ({ stem: `Box_Block${name}_${theme}`, box: { off }, theme }))),
  ...SCREENS.flatMap(([name, page]) => Object.keys(THEMES).map((theme) => ({ stem: `Screen_${name}_${theme}`, page, theme }))),
  // B-47: the six screens with the light hidden, which the kit's screens are compared with (research §1.11).
  ...SCREENS.flatMap(([name, page]) => Object.keys(THEMES).map((theme) => ({ stem: `ScreenUnlit_${name}_${theme}`, page, theme, unlit: true }))),
  ...ICON_FILES.flatMap((file) => [1, 3].map((scale) => ({ stem: `Icon_${iconName(file)}${scale === 3 ? 'X3' : ''}_Dark`, icon: { file, scale }, theme: 'Dark' }))),
  ...BUTTON_ROWS.flatMap(([style, y, w]) => BUTTON_STATES.flatMap(([st, x]) => Object.keys(THEMES).map((theme) =>
    ({ stem: `FieldButton_${style}${st}_${theme}`, page: 'R4-Actions.dc.html', theme, crop: { x: x - 8, y: y - 8, w: w + 16, h: 60 }, unlit: true })))),
  // B-17: the segmented control (320 wide, 48 tall) and the group of three buttons (96 each, 8 apart).
  ...[['Rest', 232, 1370], ['Focus', 920, 1370], ['Pressed', 232, 1466], ['Disabled', 920, 1466]].flatMap(([st, x, y]) => Object.keys(THEMES).map((theme) =>
    ({ stem: `FieldSegmented_${st}_${theme}`, page: 'R4-Actions.dc.html', theme, crop: { x: x - 8, y: y - 8, w: 336, h: 64 }, unlit: true }))),
  ...[['Rest', 232, 572], ['Pressed', 576, 572], ['Disabled', 920, 572], ['Focus', 576, 664]].flatMap(([st, x, y]) => Object.keys(THEMES).map((theme) =>
    ({ stem: `FieldButtonGroup_${st}_${theme}`, page: 'R4-Actions.dc.html', theme, crop: { x: x - 8, y: y - 8, w: 320, h: 60 }, unlit: true }))),
  // B-19: the FAB (56) at rest, pressed, focused and disabled; its morph into a sheet at 33 %, 66 % and done, which
  // the page draws inside a 160 × 96 box.
  ...[['Rest', 232, 1630], ['Pressed', 576, 1630], ['Focus', 232, 1774], ['Disabled', 404, 1774]].flatMap(([st, x, y]) => Object.keys(THEMES).map((theme) =>
    ({ stem: `FieldFab_${st}_${theme}`, page: 'R4-Actions.dc.html', theme, crop: { x: x - 8, y: y - 8, w: 72, h: 72 }, unlit: true }))),
  ...[['33', 748], ['66', 920], ['100', 1092]].flatMap(([m, x]) => Object.keys(THEMES).map((theme) =>
    ({ stem: `FieldFab_Morph${m}_${theme}`, page: 'R4-Actions.dc.html', theme, crop: { x: x - 8, y: 1602, w: 176, h: 112 }, unlit: true }))),
  // B-22: the progress indicators and the loading indicator of the Communication page.
  ...[['Linear60', 224, 318, 316, 20], ['LinearIndeterminate', 568, 318, 316, 20], ['Circular60', 920, 304, 48, 48],
    ['LoadingSmall', 230, 446, 52, 52], ['LoadingWide', 490, 446, 52, 52]].flatMap(([name, x, y, w, h]) => Object.keys(THEMES).map((theme) =>
    ({ stem: `FieldProgress_${name}_${theme}`, page: 'R4-Communication.dc.html', theme, crop: { x, y, w, h }, unlit: true }))),
  // B-25: the card on R4-Containment — one card (300 × 88) at rest, hovered, selected; two rows of 44 grown into a
  // panel, tearing with a neck, separated by card.gap; a card dragged (lifted 10 right, 4 down), focused, disabled.
  ...[['Rest', 232, 160, 316, 104], ['Hover', 576, 160, 316, 104], ['Selected', 920, 160, 316, 104],
    ['PanelJoined', 232, 304, 316, 106], ['PanelTearing', 576, 304, 316, 106], ['PanelSeparated', 920, 304, 316, 106],
    ['Dragged', 226, 452, 332, 104], ['Focus', 576, 452, 316, 104], ['Disabled', 920, 452, 316, 104]].flatMap(([st, x, y, w, h]) =>
    Object.keys(THEMES).map((theme) => ({ stem: `FieldCard_${st}_${theme}`, page: 'R4-Containment.dc.html', theme, crop: { x: x - 8, y: y - 8, w, h }, unlit: true }))),
  // B-26: the list on R4-Containment — three rows of 48 at rest; the middle one swiped 64 dp left with the trash under
  // it; hovered with a mouse, pressed, selected, focused from the keyboard, disabled.
  ...[['Rest', 224, 636, 316, 160], ['Swipe', 848, 636, 380, 170], ['Hover', 224, 844, 316, 156], ['Pressed', 568, 844, 316, 156],
    ['Selected', 912, 844, 316, 180], ['Focus', 224, 1060, 316, 156], ['Disabled', 568, 1060, 316, 156]].flatMap(([st, x, y, w, h]) =>
    Object.keys(THEMES).map((theme) => ({ stem: `FieldList_${st}_${theme}`, page: 'R4-Containment.dc.html', theme, crop: { x, y, w, h }, unlit: true }))),
  // B-33: the top app bar on R4-Navigation (390 wide) — at rest, scrolled with the accent line, large.
  ...[['Rest', 232, 160, 66], ['Scrolled', 652, 160, 66], ['Large', 232, 264, 124]].flatMap(([st, x, y, h]) =>
    Object.keys(THEMES).map((theme) => ({ stem: `FieldTopAppBar_${st}_${theme}`, page: 'R4-Navigation.dc.html', theme, crop: { x: x - 8, y: y - 8, w: 406, h }, unlit: true }))),
  // B-35: the navigation bar (390 × 64) at rest, pressed, focused; the rail (96 × 160) at rest, hovered, focused.
  ...[['BarRest', 232, 1176, 406, 76], ['BarPressed', 652, 1176, 406, 76], ['BarFocus', 232, 1288, 406, 76],
    ['RailRest', 232, 1448, 112, 172], ['RailHover', 404, 1448, 112, 172], ['RailFocus', 576, 1448, 112, 172]].flatMap(([st, x, y, w, h]) =>
    Object.keys(THEMES).map((theme) => ({ stem: `FieldNavigation_${st}_${theme}`, page: 'R4-Navigation.dc.html', theme, crop: { x: x - 8, y: y - 8, w, h }, unlit: true }))),
  // B-37: the checkbox and the radio on R4-Selection, the 20 dp form on a 48 dp target with 4 dp around it — empty,
  // selected, hovered, focused, pressed (selected), disabled (selected); the checkbox partly selected.
  ...[['Check', 558], ['Radio', 654]].flatMap(([kind, y]) =>
    [['Empty', 236], ['Selected', 408], ['Hover', 580], ['Focus', 752], ['Pressed', 924], ['Disabled', 1096]].flatMap(([st, x]) =>
      Object.keys(THEMES).map((theme) => ({ stem: `FieldSelection_${kind}${st}_${theme}`, page: 'R4-Selection.dc.html', theme, crop: { x: x - 18, y: y - 18, w: 56, h: 56 }, unlit: true })))),
  ...Object.keys(THEMES).map((theme) => ({ stem: `FieldSelection_CheckIndeterminate_${theme}`, page: 'R4-Selection.dc.html', theme, crop: { x: 218, y: 732, w: 56, h: 56 }, unlit: true })),
  // B-39: the switch on R4-Selection, its 44 × 22 track on a 48 dp target with 4 dp around — off, on, hovered,
  // focused (on), pressed (on), disabled (off).
  ...[['Off', 236], ['On', 408], ['Hover', 580], ['Focus', 752], ['Pressed', 924], ['Disabled', 1096]].flatMap(([st, x]) =>
    Object.keys(THEMES).map((theme) => ({ stem: `FieldSwitch_${st}_${theme}`, page: 'R4-Selection.dc.html', theme, crop: { x: x - 6, y: 396, w: 56, h: 56 }, unlit: true }))),
  // B-40: the slider on R4-Selection, a 300 dp line on a 48 dp target with 24 dp beside and 4 above and below — at
  // rest at 0.6, hovered, focused, grabbed, disabled; the range at 0.3–0.7, at rest and with its right knob grabbed;
  // B-97 (2026-11-22): four stops between the ends at 0.6, each stop a tick of 1.5 × 6.
  ...[['Rest', 232, 880], ['Hover', 576, 880], ['Focus', 920, 880], ['Grabbed', 232, 976], ['Disabled', 576, 976],
    ['Range', 232, 1072], ['RangeGrabbed', 576, 1072], ['Steps', 920, 1072]].flatMap(([st, x, y]) =>
    Object.keys(THEMES).map((theme) => ({ stem: `FieldSlider_${st}_${theme}`, page: 'R4-Selection.dc.html', theme, crop: { x: x - 24, y: y - 4, w: 348, h: 56 }, unlit: true }))),
  // B-44: the text field on R4-TextInputs (300 wide) — empty, focused, filled; with an error, a success, disabled; hovered.
  ...[['Empty', 232, 160, 80], ['Focus', 576, 160, 80], ['Filled', 920, 160, 80], ['Error', 232, 280, 84], ['Success', 576, 280, 84],
    ['Disabled', 920, 280, 84], ['Hover', 232, 400, 80]].flatMap(([st, x, y, h]) =>
    Object.keys(THEMES).map((theme) => ({ stem: `FieldTextField_${st}_${theme}`, page: 'R4-TextInputs.dc.html', theme, crop: { x: x - 8, y: y - 8, w: 316, h }, unlit: true }))),
  // B-16: the toggle button on R4-Actions — with a label (132 × 44) and an icon (44) — off, on, hovered, focused (on),
  // pressed (off), disabled (off).
  ...[['Label', 804, 132], ['Icon', 896, 44]].flatMap(([kind, y, w]) =>
    [['Off', 232], ['On', 404], ['Hover', 576], ['Focus', 748], ['Pressed', 920], ['Disabled', 1092]].flatMap(([st, x]) =>
      Object.keys(THEMES).map((theme) => ({ stem: `FieldToggle_${kind}${st}_${theme}`, page: 'R4-Actions.dc.html', theme, crop: { x: x - 8, y: y - 8, w: w + 16, h: 60 }, unlit: true })))),
  // B-20: the extended FAB on R4-Actions (156 × 56) — at rest, hovered, focused, pressed, disabled, half collapsed,
  // collapsed; the FAB menu closed, open, and open with an action pressed, in a crop 8 dp round the open menu.
  ...[['Rest', 232, 1950], ['Hover', 428, 1950], ['Focus', 624, 1950], ['Pressed', 820, 1950], ['Disabled', 1016, 1950],
    ['Half', 232, 2062], ['Collapsed', 428, 2062]].flatMap(([st, x, y]) =>
    Object.keys(THEMES).map((theme) => ({ stem: `FieldExtendedFab_${st}_${theme}`, page: 'R4-Actions.dc.html', theme, crop: { x: x - 8, y: y - 8, w: 172, h: 72 }, unlit: true }))),
  ...[['Closed', 256], ['Open', 556], ['Pressed', 856]].flatMap(([st, x]) =>
    Object.keys(THEMES).map((theme) => ({ stem: `FieldFabMenu_${st}_${theme}`, page: 'R4-Actions.dc.html', theme, crop: { x, y: 2210, w: 184, h: 238 }, unlit: true }))),
  // B-21: the badge on R4-Communication — a number (28 × 20 for «12»), a dot (10), and «3» on the bell.
  ...[['Number', 224, 166, 44, 36], ['Dot', 397, 171, 26, 26], ['OnIcon', 568, 158, 52, 46]].flatMap(([st, x, y, w, h]) =>
    Object.keys(THEMES).map((theme) => ({ stem: `FieldBadge_${st}_${theme}`, page: 'R4-Communication.dc.html', theme, crop: { x, y, w, h }, unlit: true }))),
  // B-23: the snackbar on R4-Communication (480 × 48) — a message, and a message with an action.
  ...[['Message', 232], ['Action', 748]].flatMap(([st, x]) =>
    Object.keys(THEMES).map((theme) => ({ stem: `FieldSnackbar_${st}_${theme}`, page: 'R4-Communication.dc.html', theme, crop: { x: x - 8, y: 864, w: 496, h: 60 }, unlit: true }))),
  // B-24: pull to refresh on R4-Communication, under the header's line — pulled 32 dp, and refreshing at 48.
  ...[['Pulling', 232], ['Refreshing', 576]].flatMap(([st, x]) =>
    Object.keys(THEMES).map((theme) => ({ stem: `FieldPull_${st}_${theme}`, page: 'R4-Communication.dc.html', theme, crop: { x: x - 8, y: 632, w: 316, h: 146 }, unlit: true }))),
  // B-27: the carousel on R4-Containment — four items at the keylines 200 / 120 / 80 / 56: at rest, the second pressed,
  // the first focused, hovered.
  ...[['Rest', 232, 1308], ['Pressed', 740, 1308], ['Focus', 232, 1476], ['Hover', 740, 1476]].flatMap(([st, x, y]) =>
    Object.keys(THEMES).map((theme) => ({ stem: `FieldCarousel_${st}_${theme}`, page: 'R4-Containment.dc.html', theme, crop: { x: x - 8, y: y - 8, w: 496, h: 132 }, unlit: true }))),
  // B-28: the bottom sheet on R4-Containment, over a phone of 390 × 224 — grown, and with an item pressed.
  ...[['Open', 232], ['Pressed', 652]].flatMap(([st, x]) =>
    Object.keys(THEMES).map((theme) => ({ stem: `FieldBottomSheet_${st}_${theme}`, page: 'R4-Containment.dc.html', theme, crop: { x: x - 8, y: 1684, w: 406, h: 236 }, unlit: true }))),
  // B-30: the dialog on R4-Containment over a phone of 390 × 224 — at rest, and with the keyboard on its confirm button.
  ...[['Rest', 232], ['Focus', 652]].flatMap(([st, x]) =>
    Object.keys(THEMES).map((theme) => ({ stem: `FieldDialog_${st}_${theme}`, page: 'R4-Containment.dc.html', theme, crop: { x: x - 8, y: 2332, w: 406, h: 236 }, unlit: true }))),
  // B-32: the section header «Сеть» with its 2 dp rule, and the 1 dp divider, on R4-Containment (300 wide).
  ...[['Header', 232, 2876, 36], ['Divider', 576, 2890, 18]].flatMap(([st, x, y, h]) =>
    Object.keys(THEMES).map((theme) => ({ stem: `FieldDivider_${st}_${theme}`, page: 'R4-Containment.dc.html', theme, crop: { x: x - 8, y: y - 6, w: 316, h }, unlit: true }))),
  // B-36: the navigation drawer on R4-Navigation (300 × 264) — the first item selected, the second hovered, pressed,
  // focused; and the two drawers of the second row.
  ...[['Rest', 232, 1704, 316], ['Hover', 576, 1704, 316], ['Pressed', 920, 1704, 316], ['Focus', 232, 2016, 316],
    ['Second', 576, 2016, 316], ['Narrow', 920, 2016, 276]].flatMap(([st, x, y, w]) =>
    Object.keys(THEMES).map((theme) => ({ stem: `FieldDrawer_${st}_${theme}`, page: 'R4-Navigation.dc.html', theme, crop: { x: x - 8, y: y - 8, w, h: 278 }, unlit: true }))),
  // B-38: the chip on R4-Selection (104 × 34) — at rest, selected, hovered, focused, pressed, disabled; and the kinds
  // (140 wide): an assist chip, a filter chip selected, an input chip, a suggestion chip.
  ...[['Rest', 232, 167, 104], ['Selected', 404, 167, 104], ['Hover', 576, 167, 104], ['Focus', 748, 167, 104],
    ['Pressed', 920, 167, 104], ['Disabled', 1092, 167, 104], ['Assist', 232, 263, 140], ['Filter', 404, 263, 140],
    ['Input', 576, 263, 140], ['Suggestion', 748, 263, 140]].flatMap(([st, x, y, w]) =>
    Object.keys(THEMES).map((theme) => ({ stem: `FieldChip_${st}_${theme}`, page: 'R4-Selection.dc.html', theme, crop: { x: x - 8, y: y - 8, w: w + 16, h: 46 }, unlit: true }))),
  // B-41: the menu on R4-Selection (200 × 144 under its anchor) — an item hovered, pressed (the last disabled),
  // focused; the combo field (300 wide) closed, hovered, focused, open with its list, disabled.
  ...[['Hover', 232], ['Pressed', 562], ['Focus', 892]].flatMap(([st, x]) =>
    Object.keys(THEMES).map((theme) => ({ stem: `FieldMenu_${st}_${theme}`, page: 'R4-Selection.dc.html', theme, crop: { x: x - 8, y: 1252, w: 216, h: 160 }, unlit: true }))),
  ...[['Rest', 232, 1456, 66], ['Hover', 576, 1456, 66], ['Focus', 920, 1456, 66], ['Open', 232, 1560, 214], ['Disabled', 576, 1560, 66]].flatMap(([st, x, y, h]) =>
    Object.keys(THEMES).map((theme) => ({ stem: `FieldCombo_${st}_${theme}`, page: 'R4-Selection.dc.html', theme, crop: { x: x - 8, y: y - 8, w: 316, h }, unlit: true }))),
  // B-18: the split button on R4-Actions (an action of 116 and an arrow of 44, 4 apart, 44 tall) — at rest, the arrow
  // hovered, focused, pressed, disabled, the arrow pressed; open, with its menu 6 dp under it.
  ...[['Rest', 232, 1036], ['Hover', 432, 1036], ['Focus', 632, 1036], ['Pressed', 832, 1036], ['Disabled', 1032, 1036], ['ArrowPressed', 232, 1128]].flatMap(([st, x, y]) =>
    Object.keys(THEMES).map((theme) => ({ stem: `FieldSplit_${st}_${theme}`, page: 'R4-Actions.dc.html', theme, crop: { x: x - 8, y: y - 8, w: 180, h: 60 }, unlit: true }))),
  ...Object.keys(THEMES).map((theme) => ({ stem: `FieldSplit_Open_${theme}`, page: 'R4-Actions.dc.html', theme, crop: { x: 484, y: 1120, w: 216, h: 160 }, unlit: true })),
  // B-45: the search bar on R4-TextInputs (300 wide, 48 tall) — empty, hovered, focused, with a query, disabled; open,
  // with its suggestions grown out of the line.
  ...[['Empty', 232, 568], ['Hover', 576, 568], ['Focus', 920, 568], ['Query', 232, 672], ['Disabled', 576, 672]].flatMap(([st, x, y]) =>
    Object.keys(THEMES).map((theme) => ({ stem: `FieldSearch_${st}_${theme}`, page: 'R4-TextInputs.dc.html', theme, crop: { x: x - 8, y: y - 4, w: 324, h: 64 }, unlit: true }))),
  ...Object.keys(THEMES).map((theme) => ({ stem: `FieldSearch_Open_${theme}`, page: 'R4-TextInputs.dc.html', theme, crop: { x: 224, y: 772, w: 324, h: 160 }, unlit: true })),
  // B-29: the side sheet on R4-Containment — modal, over a window under its scrim, and standard, beside the content.
  ...[['Modal', 232, 504], ['Standard', 740, 508]].flatMap(([st, x, w]) =>
    Object.keys(THEMES).map((theme) => ({ stem: `FieldSideSheet_${st}_${theme}`, page: 'R4-Containment.dc.html', theme, crop: { x: x - 8, y: 2004, w: w + 8, h: 244 }, unlit: true }))),
  // B-31: the tooltip on R4-Containment — plain (256 × 32) by its carrier, and rich (256 wide) with a title and an action.
  ...[['Plain', 232], ['Rich', 576]].flatMap(([st, x]) =>
    Object.keys(THEMES).map((theme) => ({ stem: `FieldTooltip_${st}_${theme}`, page: 'R4-Containment.dc.html', theme, crop: { x: x - 8, y: 2652, w: 272, h: 132 }, unlit: true }))),
  // B-34: the bottom app bar on R4-Navigation (72 tall) — at rest, an action pressed, focused, hovered; the floating
  // toolbar (56 tall, a capsule) at rest, pressed, focused, hovered, and vertical.
  ...[['Rest', 232, 472], ['Pressed', 652, 472], ['Focus', 232, 592], ['Hover', 652, 592]].flatMap(([st, x, y]) =>
    Object.keys(THEMES).map((theme) => ({ stem: `FieldBottomBar_${st}_${theme}`, page: 'R4-Navigation.dc.html', theme, crop: { x: x - 8, y: y - 4, w: 424, h: 80 }, unlit: true }))),
  ...[['Rest', 232], ['Pressed', 482], ['Focus', 732], ['Hover', 982]].flatMap(([st, x]) =>
    Object.keys(THEMES).map((theme) => ({ stem: `FieldToolbar_${st}_${theme}`, page: 'R4-Navigation.dc.html', theme, crop: { x: x - 8, y: 752, w: 240, h: 70 }, unlit: true }))),
  ...Object.keys(THEMES).map((theme) => ({ stem: `FieldToolbar_Vertical_${theme}`, page: 'R4-Navigation.dc.html', theme, crop: { x: 224, y: 856, w: 72, h: 230 }, unlit: true })),
  // B-42: the date picker on R4-Selection (328 wide) — a day selected, today framed, a day hovered, one focused, two
  // unavailable; and a range.
  ...[['Single', 232], ['Range', 740]].flatMap(([st, x]) =>
    Object.keys(THEMES).map((theme) => ({ stem: `FieldDatePicker_${st}_${theme}`, page: 'R4-Selection.dc.html', theme, crop: { x: x - 8, y: 1852, w: 344, h: 450 }, unlit: true }))),
  // B-43: the time picker on R4-Selection (328 × 288) — at rest, the hours mid-scroll (14 dp down), the minutes focused.
  ...[['Rest', 232], ['Scrolling', 576], ['Focus', 920]].flatMap(([st, x]) =>
    Object.keys(THEMES).map((theme) => ({ stem: `FieldTimePicker_${st}_${theme}`, page: 'R4-Selection.dc.html', theme, crop: { x: x - 8, y: 2868, w: 344, h: 302 }, unlit: true }))),
  // B-46: the scrollbar on R4-Navigation — at rest, hovered, grabbed — in its row of 160.
  ...Object.keys(THEMES).map((theme) => ({ stem: `FieldScrollbar_Row_${theme}`, page: 'R4-Navigation.dc.html', theme, crop: { x: 224, y: 2608, w: 200, h: 172 }, unlit: true })),
  ...PRIMITIVES.flatMap((p) => Object.keys(THEMES).map((theme) => ({ stem: `Prim_${p.name}_${theme}`, page: 'R2-Principles.dc.html', theme, crop: p.crop, shapes: p.shapes, unlit: true }))),
];

const FACES = [['roboto_light.ttf', 300], ['roboto_regular.ttf', 400], ['roboto_medium.ttf', 500], ['roboto_bold.ttf', 700]];
const fontCss = FACES.map(([file, weight]) =>
  `@font-face{font-family:'Roboto';font-style:normal;font-weight:${weight};font-display:block;` +
  `src:url(data:font/ttf;base64,${readFileSync(join(FONTS, file)).toString('base64')}) format('truetype')}`).join('\n');

class Cdp {
  constructor(ws) {
    this.ws = ws; this.id = 0; this.pending = new Map(); this.listeners = [];
    ws.addEventListener('message', (event) => {
      const msg = JSON.parse(event.data);
      if (msg.id && this.pending.has(msg.id)) {
        const { ok, fail } = this.pending.get(msg.id); this.pending.delete(msg.id);
        msg.error ? fail(new Error(`${msg.error.message} ${msg.error.data ?? ''}`)) : ok(msg.result);
      } else for (const l of this.listeners) l(msg);
    });
  }
  send(method, params = {}, sessionId) {
    const id = ++this.id;
    this.ws.send(JSON.stringify({ id, method, params, sessionId }));
    return new Promise((ok, fail) => this.pending.set(id, { ok, fail }));
  }
  once(method, sessionId) {
    return new Promise((ok) => {
      const l = (msg) => { if (msg.method === method && msg.sessionId === sessionId) { this.listeners.splice(this.listeners.indexOf(l), 1); ok(msg.params); } };
      this.listeners.push(l);
    });
  }
}

async function launch(chrome) {
  const profile = mkdtempSync(join(tmpdir(), 'field-refs-'));
  const proc = spawn(chrome, ['--headless=new', '--remote-debugging-port=0', `--user-data-dir=${profile}`, '--allow-file-access-from-files',
    '--force-device-scale-factor=1', '--hide-scrollbars', '--disable-gpu', '--no-first-run', '--no-default-browser-check', 'about:blank'], { stdio: 'ignore' });
  const portFile = join(profile, 'DevToolsActivePort');
  for (let i = 0; i < 100 && !existsSync(portFile); i++) await sleep(100);
  const [port, path] = readFileSync(portFile, 'utf8').trim().split('\n');
  const ws = new WebSocket(`ws://127.0.0.1:${port}${path}`);
  await new Promise((ok, fail) => { ws.onopen = ok; ws.onerror = fail; });
  const version = (await fetch(`http://127.0.0.1:${port}/json/version`).then((r) => r.json())).Browser;
  const exited = new Promise((ok) => proc.once('exit', ok));
  // A `process.exit` inside the caller's `try` (the --boxes and --page modes), an uncaught throw or a signal skips
  // the caller's `finally`: Chrome and its profile then outlived the script — twenty of them, 4.4 GB, in one day.
  // Whatever ends this process takes Chrome and the profile with it.
  const reap = () => {
    try { proc.kill('SIGKILL'); } catch {}
    try { rmSync(profile, { recursive: true, force: true }); } catch {}
  };
  process.once('exit', reap);
  for (const [signal, code] of [['SIGINT', 130], ['SIGTERM', 143], ['SIGHUP', 129]]) {
    process.once(signal, () => { reap(); process.exit(code); });
  }
  return {
    cdp: new Cdp(ws),
    version,
    close: async () => {
      ws.close();
      proc.kill();
      await exited;
      rmSync(profile, { recursive: true, force: true, maxRetries: 5 });
      process.removeListener('exit', reap);
    },
  };
}

async function tab(cdp, width, height, url) {
  const { targetId } = await cdp.send('Target.createTarget', { url: 'about:blank' });
  const { sessionId } = await cdp.send('Target.attachToTarget', { targetId, flatten: true });
  const errors = [];
  const listener = (msg) => {
    if (msg.sessionId !== sessionId) return;
    if (msg.method === 'Runtime.exceptionThrown') errors.push(msg.params.exceptionDetails.exception?.description ?? msg.params.exceptionDetails.text);
    if (msg.method === 'Fetch.requestPaused') {
      cdp.send('Fetch.fulfillRequest', { requestId: msg.params.requestId, responseCode: 200, responseHeaders: [{ name: 'Content-Type', value: 'text/css' }],
        body: Buffer.from(fontCss).toString('base64') }, sessionId);
    }
  };
  cdp.listeners.push(listener);
  await cdp.send('Page.enable', {}, sessionId);
  await cdp.send('Runtime.enable', {}, sessionId);
  await cdp.send('Fetch.enable', { patterns: [{ urlPattern: '*fonts.googleapis.com*' }] }, sessionId);
  await cdp.send('Emulation.setDeviceMetricsOverride', { width, height, deviceScaleFactor: 1, mobile: false }, sessionId);
  const evaluate = async (expression) => {
    const r = await cdp.send('Runtime.evaluate', { expression, awaitPromise: true, returnByValue: true }, sessionId);
    if (r.exceptionDetails) throw new Error(r.exceptionDetails.exception?.description ?? r.exceptionDetails.text);
    return r.result.value;
  };
  if (url) {
    const loaded = cdp.once('Page.loadEventFired', sessionId);
    await cdp.send('Page.navigate', { url }, sessionId);
    await loaded;
  }
  return {
    evaluate, errors,
    shot: async (r) => Buffer.from((await cdp.send('Page.captureScreenshot', { format: 'png', clip: { x: r.x, y: r.y, width: r.w, height: r.h, scale: 1 } }, sessionId)).data, 'base64'),
    close: async () => { cdp.listeners.splice(cdp.listeners.indexOf(listener), 1); await cdp.send('Target.closeTarget', { targetId }); },
  };
}

const settle = 'new Promise(r => requestAnimationFrame(() => requestAnimationFrame(() => setTimeout(() => r(true), 150))))';
const ready = `new Promise((ok, fail) => { const t0 = Date.now(); (function poll() {
  if (document.querySelector('.fu')) return document.fonts.ready.then(() => ok(true));
  if (Date.now() - t0 > 10000) return fail(new Error('the page never rendered its .fu root'));
  setTimeout(poll, 50); })(); })`;

async function textProbe(cdp, p) {
  const w = 360, h = p.line + 8;
  const t = await tab(cdp, w, h, null);
  await t.evaluate(`(() => { document.documentElement.style.margin = document.body.style.margin = '0';
    document.head.innerHTML = '<style>' + ${JSON.stringify(fontCss)} + '</style>';
    document.body.innerHTML = '<div style="position:relative;width:${w}px;height:${h}px;background:${GROUND.Dark}">' +
      '<span style="position:absolute;left:10px;top:4px;white-space:nowrap;font-family:Roboto;font-weight:${p.weight};font-size:${p.size}px;' +
      'line-height:${p.line}px;letter-spacing:${p.tracking}em;${p.caps ? 'text-transform:uppercase;' : ''}color:${TEXT.Dark}">${p.text}</span></div>'; return true; })()`);
  await t.evaluate('document.fonts.ready.then(() => true)');
  await t.evaluate(settle);
  const png = await t.shot({ x: 0, y: 0, w, h });
  await t.close();
  return { png, rect: { x: 0, y: 0, w, h, ...p, left: 10, top: 4, ground: GROUND.Dark, ink: TEXT.Dark } };
}

// The block of the static sheets: a fill inside a 1.5 dp edge, radius 2 (shape.radius, edge.width), drawn as the sheets draw
// it — the outer shape filled with the line colour, the inner one inset by 1.5 filled with the surface — in SVG. Not a CSS
// border: Chrome draws a 1.5 px border 1 px wide at device scale 1 (measured: 320 px of 12 800 apart).
async function boxProbe(cdp, ref) {
  const w = 160, h = 80, off = ref.box.off, dark = ref.theme === 'Dark';
  const line = dark ? '#616A71' : '#6E767B', surf = dark ? '#161D22' : '#FBFCFD';
  const t = await tab(cdp, w, h, null);
  await t.evaluate(`(() => { document.documentElement.style.margin = document.body.style.margin = '0';
    document.body.innerHTML = '<div style="position:relative;width:${w}px;height:${h}px;background:${GROUND[ref.theme]}">' +
      '<svg width="${w}" height="${h}" style="position:absolute;left:0;top:0">' +
      '<rect x="${16 + off}" y="${16 + off}" width="120" height="44" rx="2" fill="${line}"></rect>' +
      '<rect x="${17.5 + off}" y="${17.5 + off}" width="117" height="41" rx="0.5" fill="${surf}"></rect></svg></div>'; return true; })()`);
  await t.evaluate(settle);
  const png = await t.shot({ x: 0, y: 0, w, h });
  await t.close();
  return { png, rect: { x: 0, y: 0, w, h, left: 16 + off, top: 16 + off, bw: 120, bh: 44, line, surf, ground: GROUND[ref.theme] } };
}

async function iconProbe(cdp, ref) {
  const k = ref.icon.scale, size = 24 * k, pad = 4 * k, w = size + 2 * pad;
  const svg = readFileSync(join(ROOT, 'reference/design-system/icons', ref.icon.file), 'utf8')
    .replace(/ width="24"/, ` width="${size}"`).replace(/ height="24"/, ` height="${size}"`);
  const t = await tab(cdp, w, w, null);
  await t.evaluate(`(() => { document.documentElement.style.margin = document.body.style.margin = '0';
    document.body.innerHTML = '<div style="position:relative;width:${w}px;height:${w}px;background:${GROUND.Dark};color:${TEXT.Dark}">' +
      '<div style="position:absolute;left:${pad}px;top:${pad}px;width:${size}px;height:${size}px;line-height:0">' + ${JSON.stringify(svg)} + '</div></div>'; return true; })()`);
  await t.evaluate(settle);
  const png = await t.shot({ x: 0, y: 0, w, h: w });
  await t.close();
  return { png, rect: { x: 0, y: 0, w, h: w, size, pad, file: ref.icon.file, ground: GROUND.Dark, ink: TEXT.Dark } };
}

const HIDE_LIGHT = `(() => { const s = document.createElement('style'); s.textContent =
  'svg:has(mask), svg:has([mask]), svg:has(filter) { visibility: hidden !important } [style*="drop-shadow"] { filter: none !important }';
  document.head.appendChild(s); return true; })()`;

async function screen(cdp, ref, { lightOff = ref.unlit ?? false } = {}) {
  const board = BOARDS[ref.page];
  const t = await tab(cdp, board.w, board.h, pathToFileURL(join(CANVAS, ref.page)).href);
  await t.evaluate(ready);
  await t.evaluate(`(() => { document.querySelectorAll('.fu').forEach((e) => { e.setAttribute('data-theme', '${THEMES[ref.theme]}'); e.setAttribute('data-accent', 'cyan'); }); return true; })()`);
  if (lightOff) await t.evaluate(HIDE_LIGHT);
  await t.evaluate(settle);
  if (t.errors.length) throw new Error(`${ref.page}: ${t.errors.join('; ')}`);
  const r = ref.crop ?? { x: 0, y: 0, w: board.w, h: board.h };
  const png = await t.shot(r);
  await t.close();
  return { png, rect: { ...r, ...(ref.shapes ? { shapes: ref.shapes } : {}) } };
}

// ---- pixels -------------------------------------------------------------------------------------------
function pixels(png) {
  const w = png.readUInt32BE(16), h = png.readUInt32BE(20), type = png[25], bpp = type === 6 ? 4 : 3;
  const chunks = [];
  for (let o = 8; o < png.length;) {
    const len = png.readUInt32BE(o), kind = png.toString('ascii', o + 4, o + 8);
    if (kind === 'IDAT') chunks.push(png.subarray(o + 8, o + 8 + len));
    o += 12 + len;
  }
  const raw = inflateSync(Buffer.concat(chunks)), stride = w * bpp, out = Buffer.alloc(h * stride);
  for (let y = 0; y < h; y++) {
    const f = raw[y * (stride + 1)], src = raw.subarray(y * (stride + 1) + 1, (y + 1) * (stride + 1)), row = y * stride;
    for (let x = 0; x < stride; x++) {
      const a = x >= bpp ? out[row + x - bpp] : 0, b = y ? out[row - stride + x] : 0, c = x >= bpp && y ? out[row - stride + x - bpp] : 0;
      const p = a + b - c, pa = Math.abs(p - a), pb = Math.abs(p - b), pc = Math.abs(p - c);
      const pred = [0, a, b, (a + b) >> 1, pa <= pb && pa <= pc ? a : pb <= pc ? b : c][f];
      out[row + x] = (src[x] + pred) & 255;
    }
  }
  return { w, h, bpp, data: out };
}

// Pixels whose channels differ by more than 16 (parity's threshold).
function apart(a, b) {
  const p = pixels(a), q = pixels(b);
  if (p.w !== q.w || p.h !== q.h) return Infinity;
  let n = 0;
  for (let i = 0; i < p.w * p.h; i++) {
    let m = 0;
    for (let c = 0; c < 3; c++) m = Math.max(m, Math.abs(p.data[i * p.bpp + c] - q.data[i * q.bpp + c]));
    if (m > 16) n++;
  }
  return n;
}

// ---- main ---------------------------------------------------------------------------------------------
const argv = process.argv.slice(2);
const check = argv.includes('--check');
const sha = (file) => createHash('sha256').update(readFileSync(file)).digest('hex');
const inputs = () => ({
  pages: Object.fromEntries([...new Set(REFERENCES.filter((r) => r.page).map((r) => r.page))].map((p) => [p, sha(join(CANVAS, p))])),
  scripts: { 'support.js': sha(join(CANVAS, 'support.js')) },
  fonts: Object.fromEntries(FACES.map(([file]) => [file, sha(join(FONTS, file))])),
  icons: Object.fromEntries(ICON_FILES.map((f) => [f, sha(join(ROOT, 'reference/design-system/icons', f))])),
});

if (argv.includes('--manifest')) {
  const m = JSON.parse(readFileSync(join(OUT, 'manifest.json'), 'utf8'));
  const now = inputs();
  const moved = [
    ...['pages', 'scripts', 'fonts', 'icons'].flatMap((k) => Object.keys({ ...now[k], ...m[k] }).filter((f) => now[k][f] !== m[k][f]).map((f) => `${f} changed`)),
    ...REFERENCES.filter((r) => !m.references.some((x) => x.stem === r.stem)).map((r) => `${r.stem} not rendered`),
    ...m.references.filter((r) => !existsSync(join(OUT, `${r.stem}.png`))).map((r) => `${r.stem}.png missing`),
    ...m.references.filter((r) => existsSync(join(OUT, `${r.stem}.png`)) && sha(join(OUT, `${r.stem}.png`)) !== r.sha).map((r) => `${r.stem}.png edited`),
  ];
  if (moved.length) { console.error(`design references are stale: ${moved.join(', ')}; run make references`); process.exit(1); }
  console.log(`design-references: ${m.references.length} references match the vendored pages, runtime and fonts`);
  process.exit(0);
}

const chrome = argv.includes('--chrome') ? argv[argv.indexOf('--chrome') + 1] : '/Applications/Google Chrome.app/Contents/MacOS/Google Chrome';
const { cdp, version, close } = await launch(chrome);
try {
  if (argv.includes('--boxes')) {
    // Every drawn shape of an artboard with its box and paint, and every text with its box: to find a crop.
    const page = argv[argv.indexOf('--boxes') + 1] + '.dc.html';
    const board = BOARDS[page];
    const t = await tab(cdp, board.w, board.h, pathToFileURL(join(CANVAS, page)).href);
    await t.evaluate(ready);
    const rows = await t.evaluate(`(() => {
      const r = (e) => { const b = e.getBoundingClientRect(); return [b.x, b.y, b.width, b.height].map((v) => Math.round(v * 100) / 100).join(' '); };
      const out = [];
      document.querySelectorAll('svg path, svg rect, svg circle').forEach((e) => {
        if (e.closest('defs') || e.closest('mask')) return;
        out.push('shape ' + r(e) + ' ' + (e.getAttribute('style') || e.getAttribute('fill') || ''));
      });
      document.querySelectorAll('p, span, h1, h2, h3, button, div').forEach((e) => {
        const own = [...e.childNodes].filter((n) => n.nodeType === 3).map((n) => n.textContent.trim()).join(' ').trim();
        if (own) out.push('text ' + r(e) + ' ' + own);
      });
      return out;
    })()`);
    console.log(rows.join('\n'));
    await t.close();
    process.exit(0);
  }
  if (argv.includes('--page')) {
    const page = argv[argv.indexOf('--page') + 1] + '.dc.html';
    const theme = argv.includes('--theme') && argv[argv.indexOf('--theme') + 1] === 'light' ? 'Light' : 'Dark';
    const lightOff = argv.includes('--unlit');
    const { png } = await screen(cdp, { page, theme }, { lightOff });
    mkdirSync(join(ROOT, 'build/references'), { recursive: true });
    const file = join(ROOT, 'build/references', `${page.replace('.dc.html', '')}_${theme}${lightOff ? '_Unlit' : ''}.png`);
    writeFileSync(file, png);
    console.log(`wrote ${file}`);
    process.exit(0);
  }
  const shots = new Map();
  for (const ref of REFERENCES) {
    if (ref.text) shots.set(ref.stem, await textProbe(cdp, ref.text));
    else if (ref.box) shots.set(ref.stem, await boxProbe(cdp, ref));
    else if (ref.icon) shots.set(ref.stem, await iconProbe(cdp, ref));
    else if (ref.crop) shots.set(ref.stem, await screen(cdp, ref));
    else {
      const lit = await screen(cdp, ref);
      const unlit = await screen(cdp, ref, { lightOff: true });
      lit.rect.lightPixels = apart(lit.png, unlit.png);
      shots.set(ref.stem, lit);
    }
  }
  // Chrome's own noise between two renders of one unchanged reference: pixels apart by more than 16.
  const FLOOR = 5;
  const stale = [], unsteady = [];
  if (!check) mkdirSync(OUT, { recursive: true });
  for (const ref of REFERENCES) {
    const target = join(OUT, `${ref.stem}.png`), { png } = shots.get(ref.stem);
    if (check) {
      if (!existsSync(target)) { stale.push(ref.stem); continue; }
      const committed = readFileSync(target);
      if (committed.equals(png)) continue;
      const n = apart(committed, png);
      if (n > FLOOR) stale.push(`${ref.stem} (${n} px)`); else unsteady.push(`${ref.stem} (${n} px)`);
    } else if (existsSync(target) && !readFileSync(target).equals(png) && apart(readFileSync(target), png) <= FLOOR) {
      unsteady.push(`${ref.stem} (kept)`);
    } else writeFileSync(target, png);
  }
  if (unsteady.length) console.log(`design-references: not byte-identical, within ${FLOOR} px: ${unsteady.join(', ')}`);
  if (check) {
    if (stale.length) { console.error(`design references differ from a fresh render in ${version}: ${stale.join(', ')}`); process.exit(1); }
    console.log(`design-references: ${REFERENCES.length} references match a fresh render in ${version}`);
  } else {
    const manifest = {
      browser: version, scale: 1, ...inputs(),
      references: REFERENCES.map((r) => ({ stem: r.stem, page: r.page, theme: r.theme, sha: sha(join(OUT, `${r.stem}.png`)), ...shots.get(r.stem).rect })),
    };
    writeFileSync(join(OUT, 'manifest.json'), JSON.stringify(manifest, null, 2) + '\n');
    console.log(`design-references: ${REFERENCES.length} references written with ${version}`);
    for (const r of manifest.references.filter((x) => x.lightPixels !== undefined)) console.log(`  ${r.stem}: the light changes ${r.lightPixels} px of ${r.w * r.h} (${(100 * r.lightPixels / (r.w * r.h)).toFixed(2)} %)`);
  }
} finally {
  await close();
}
