// B-07: tokens.json as one committed Kotlin file (research D8).
//
// Writes field-core/src/commonMain/kotlin/io/github/youndie/field/tokens/FieldTokens.kt from
// reference/design-system/tokens.json, and holds the tokens against the event engine's own `cfg()` and
// inline constants in canvas/R5-Medium.dc.html: where both name a value they must agree, or the run fails —
// except the disagreements listed in KNOWN, each with its cause, which must still occur.
//
//   node scripts/tokens.mjs           write the file
//   node scripts/tokens.mjs --check   exit 1 if the file is stale or the two sources disagree beyond KNOWN
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const design = path.join(root, 'reference', 'design-system');
const out = path.join(root, 'field-core', 'src', 'commonMain', 'kotlin', 'io', 'github', 'youndie', 'field', 'tokens', 'FieldTokens.kt');
const check = process.argv.includes('--check');
const T = JSON.parse(fs.readFileSync(path.join(design, 'tokens.json'), 'utf8'));
const engineSrc = fs.readFileSync(path.join(design, 'canvas', 'R5-Medium.dc.html'), 'utf8');
const cfg = JSON.parse(engineSrc.match(/cfg\(\) \{\s*return (\{.*\});/)[1]);

// ---- the tokens against the engine ------------------------------------------------------------------------
const hex = (rgb) => '#' + rgb.map((v) => v.toString(16).padStart(2, '0').toUpperCase()).join('');
const inline = (re) => {
  const m = engineSrc.match(re);
  if (!m) throw new Error(`not in the engine: ${re}`);
  return Number(m[1]);
};
const ev = T.medium.events;
const pairs = [
  ['field.press', T.field['field.press'], cfg.press],
  ['medium.contour', T.medium['medium.contour'], cfg.amp],
  ['edge.width', T.shape['edge.width'], cfg.edgeW],
  ['medium.brightness', T.medium['medium.brightness'], cfg.bright],
  ['light.radius', T.light['light.radius'], cfg.lightR],
  ['light.ground', T.light['light.ground'], cfg.groundA],
  ['light.fill', T.light['light.fill'], cfg.fillA],
  ['light.edge', T.light['light.edge'], cfg.edgeA],
  ['light.mask.floor', T.light['light.mask'].floor, cfg.cloudLo],
  ['light.mask.patchMax', T.light['light.mask'].patchMax, inline(/xx \/ (\d+) - ct \* 0\.16/)],
  ['light.mask.patchMin', T.light['light.mask'].patchMin, inline(/xx \/ (\d+) \+ ct \* 0\.22/)],
  ['light.breath', T.light['light.breath'], Math.round(2 * Math.PI / inline(/Math\.sin\(ct \* ([\d.]+)\)/) * 1000)],
  ['field.morph', T.field['field.morph'], cfg.morph],
  ['field.split', T.field['field.split'], cfg.split],
  ['field.merge', T.field['field.merge'], cfg.merge],
  ['card.gap', T.shape['card.gap'], cfg.gap],
  ['medium.speed', T.medium['medium.speed'], cfg.wave.speed],
  ['medium.wavelength', T.medium['medium.wavelength'], cfg.wave.lam],
  ['medium.damping', T.medium['medium.damping'], cfg.wave.damp * 1000],
  ['medium.reach', T.medium['medium.reach'], cfg.wave.reach],
  ['medium.cell', T.medium['medium.cell'], cfg.cell],
  ['medium.tap.decay', ev['medium.tap'].decay, cfg.wave.damp * 1000],
  ['medium.release.decay', ev['medium.release'].decay, cfg.wave.damp * 1000],
  ['medium.wake.amplitude', ev['medium.wake'].amplitude, inline(/amp: ([\d.]+), local: 0, reach: 90/)],
  ['medium.wake.reach', ev['medium.wake'].reach, inline(/amp: 0\.35, local: 0, reach: (\d+)/)],
  ['medium.wake.everyDp', ev['medium.wake'].everyDp, inline(/Math\.abs\(tx - d\.wx\) > (\d+)/)],
  ['medium.pulse.period', ev['medium.pulse'].period, inline(/s\.nextPulse \+= ([\d.]+)/) * 1000],
  ['medium.pulse.amplitude', ev['medium.pulse'].amplitude, inline(/amp: ([\d.]+), local: 0, lam: 40/)],
  ['medium.pulse.wavelength', ev['medium.pulse'].wavelength, inline(/local: 0, lam: (\d+) \}/)],
  ['medium.jolt.gap', ev['medium.jolt'].gap, inline(/reach: 150, delay: (\d+)/)],
  ['medium.jolt.wavelength', ev['medium.jolt'].wavelength, inline(/lam: (\d+), reach: 150, delay/)],
  ['medium.jolt.reach', ev['medium.jolt'].reach, inline(/lam: 20, reach: (\d+), delay/)],
  ['medium.swell.amplitude', ev['medium.swell'].amplitude, inline(/amp: ([\d.]+), lam: 80, speed: 540/)],
  ['medium.swell.wavelength', ev['medium.swell'].wavelength, inline(/lam: (\d+), speed: 540/)],
  ['medium.swell.speed', ev['medium.swell'].speed, inline(/lam: 80, speed: (\d+)/)],
  ['medium.swell.reach', ev['medium.swell'].reach, inline(/speed: 540, reach: (\d+)/)],
];
for (const th of ['dark', 'light']) {
  const c = T.color.themes[th], e = cfg.themes[th];
  pairs.push([`${th}.ground`, c.ground.hex, hex(e.ground)], [`${th}.surface`, c.surface.hex, hex(e.fill)], [`${th}.line`, c.line.hex, hex(e.edge)], [`${th}.divider`, c.divider.hex, hex(e.divider)]);
  pairs.push([`${th}.error`, T.color.semantic.error[th].hex, hex(e.err)], [`${th}.success`, T.color.semantic.success[th].hex, hex(e.ok)]);
  for (const a of ['cyan', 'amber', 'violet']) {
    pairs.push([`${a}.${th}.accent`, T.color.accents[a][th].accent.hex, hex(cfg.accents[th][a].accent)]);
    pairs.push([`${a}.${th}.accentFill`, T.color.accents[a][th].accentFill.hex, hex(cfg.accents[th][a].accDim)]);
  }
}
// Each with its cause; a known disagreement that no longer occurs fails too.
const KNOWN = {
  // The engine breathes at sin(ct · 0.785): a period of 2π / 0.785 = 8.004 s, which the token rounds to 8 s.
  'light.breath': [8000, 8004],
};
const problems = [];
// 2026-11-22: `overlay.fade` is named twice, in `field` (2026-11-21) and in `motion`; the two must agree.
if (T.motion['overlay.fade'] !== T.field['overlay.fade']) problems.push(`overlay.fade: field ${T.field['overlay.fade']}, motion ${T.motion['overlay.fade']}`);
for (const [name, token, engine] of pairs) {
  const same = typeof token === 'number' ? Math.abs(token - engine) < 1e-9 : token === engine;
  if (KNOWN[name]) {
    if (same || KNOWN[name][0] !== token || KNOWN[name][1] !== engine) problems.push(`${name}: listed as known (${KNOWN[name]}) but the sources now give ${token} and ${engine}`);
  } else if (!same) problems.push(`${name}: tokens.json ${token}, the engine ${engine}`);
}

// ---- Kotlin ---------------------------------------------------------------------------------------------
const num = (x) => (Number.isInteger(x) ? `${x}.0` : String(x));
const col = (h) => `Color(0xFF${h.slice(1).toUpperCase()})`;
const themeCls = (th) => {
  const c = T.color.themes[th], s = T.color.semantic;
  return [
    'FieldThemeTokens(',
    `            ground = ${col(c.ground.hex)},`,
    `            surface = ${col(c.surface.hex)},`,
    `            line = ${col(c.line.hex)},`,
    `            text = ${col(c.text.hex)},`,
    `            muted = ${col(c.muted.hex)},`,
    `            disabled = ${col(c.disabled.hex)},`,
    `            divider = ${col(c.divider.hex)},`,
    `            error = ${col(s.error[th].hex)},`,
    `            success = ${col(s.success[th].hex)},`,
    `            warning = ${col(s.warning[th].hex)},`,
    '        )',
  ].join('\n');
};
const acc = (a, th) => `FieldAccentTokens(accent = ${col(T.color.accents[a][th].accent.hex)}, accentFill = ${col(T.color.accents[a][th].accentFill.hex)})`;
const role = (name) => {
  const r = T.typography.roles[name];
  return `FieldTypeRole(size = ${num(r.size)}, lineHeight = ${num(r.lineHeight)}, weight = ${r.weight}, caps = ${!!r.caps}, tracking = ${num(r.tracking ?? 0)})`;
};
const d = (name, v) => `        const val ${name}: Double = ${num(v)}`;
const i = (name, v) => `        const val ${name}: Int = ${v}`;
const kt = [
  `// Generated by scripts/tokens.mjs from reference/design-system/tokens.json (${T.meta.generated}). Do not edit.`,
  '@file:Suppress("ktlint")',
  '',
  'package io.github.youndie.field.tokens',
  '',
  'import androidx.compose.ui.graphics.Color',
  '',
  '/** The roles of one theme (tokens.json `color.themes`, `color.semantic`). */',
  'internal class FieldThemeTokens(',
  ...['ground', 'surface', 'line', 'text', 'muted', 'disabled', 'divider', 'error', 'success', 'warning'].map((n) => `    val ${n}: Color,`),
  ')',
  '',
  '/** One accent in one theme (tokens.json `color.accents`): the accent and its fill, the accent at `accent.fill` over the ground. */',
  'internal class FieldAccentTokens(',
  '    val accent: Color,',
  '    val accentFill: Color,',
  ')',
  '',
  '/** One type role (tokens.json `typography.roles`): size and line height in sp, weight, capitals, tracking in em. */',
  'internal class FieldTypeRole(',
  '    val size: Double,',
  '    val lineHeight: Double,',
  '    val weight: Int,',
  '    val caps: Boolean,',
  '    val tracking: Double,',
  ')',
  '',
  "/** tokens.json, every value by its name; dp, ms and shares 0..1 as the file's `meta.units` says. */",
  'internal object FieldTokens {',
  `    val Dark: FieldThemeTokens =\n        ${themeCls('dark')}`,
  '',
  `    val Light: FieldThemeTokens =\n        ${themeCls('light')}`,
  '',
  `    val CyanDark: FieldAccentTokens = ${acc('cyan', 'dark')}`,
  `    val CyanLight: FieldAccentTokens = ${acc('cyan', 'light')}`,
  `    val AmberDark: FieldAccentTokens = ${acc('amber', 'dark')}`,
  `    val AmberLight: FieldAccentTokens = ${acc('amber', 'light')}`,
  `    val VioletDark: FieldAccentTokens = ${acc('violet', 'dark')}`,
  `    val VioletLight: FieldAccentTokens = ${acc('violet', 'light')}`,
  '',
  '    /** `color.rules.accent.fill`: the accent fill is the accent at this share over the ground. */',
  `    const val ACCENT_FILL: Double = ${num(T.color.rules['accent.fill'])}`,
  '',
  '    internal object Shape {',
  d('LINE', T.shape['shape.line']), d('RADIUS', T.shape['shape.radius']), d('EDGE_WIDTH', T.shape['edge.width']),
  d('SELECT_BAR', T.shape['select.bar']), d('DIVIDER_WIDTH', T.shape['divider.width']), d('CARD_GAP', T.shape['card.gap']),
  d('TOUCH_MIN', T.shape['touch.min']),
  '    }',
  '',
  '    /** tokens.json `light`; named Glow so it does not read as the light theme. */',
  '    internal object Glow {',
  d('RADIUS', T.light['light.radius']), d('GROUND', T.light['light.ground']), d('FILL', T.light['light.fill']), d('EDGE', T.light['light.edge']),
  d('MASK_FLOOR', T.light['light.mask'].floor), d('MASK_PATCH_MIN', T.light['light.mask'].patchMin), d('MASK_PATCH_MAX', T.light['light.mask'].patchMax),
  i('MASK_OCTAVES', T.light['light.mask'].octaves), d('BREATH_MS', T.light['light.breath']),
  '    }',
  '',
  '    internal object Field {',
  d('PRESS', T.field['field.press']), d('MORPH_MS', T.field['field.morph']), d('BLEND', T.field['field.blend']), d('SPLIT_MS', T.field['field.split']),
  d('MERGE_MS', T.field['field.merge']), d('NECK_BREAK_AT', T.field['field.neck'].breakAt), d('NECK_POWER', T.field['field.neck'].power),
  d('FOCUS_OFFSET', T.field['focus.offset']), d('FOCUS_WIDTH', T.field['focus.width']),
  '',
  '        /** `overlay.fade` (2026-11-21): a dialog with its scrim, and a menu under reduced motion (B-69, B-71). */',
  d('OVERLAY_FADE_MS', T.field['overlay.fade']),
  '    }',
  '',
  `    /** tokens.json \`motion\` (2026-11-22), every duration in ms: «${T.motion.easing}». */`,
  '    internal object Motion {',
  '        /** `select.change`: a selection turns (a toggle, a checkbox, a chip, a card, a list row, a day). */',
  d('SELECT_CHANGE_MS', T.motion['select.change']),
  '',
  '        /** `press.fade`: a press eases in and out; the slider\'s knob catches the finger after the slop. */',
  d('PRESS_FADE_MS', T.motion['press.fade']),
  '',
  '        /** `overlay.fade`: an overlay fades in and out; the same value as [Field.OVERLAY_FADE_MS]. */',
  d('OVERLAY_FADE_MS', T.motion['overlay.fade']),
  '',
  '        /** `value.change`: a value runs to its new place (a progress fill). */',
  d('VALUE_CHANGE_MS', T.motion['value.change']),
  '    }',
  '',
  '    /**',
  '     * tokens.json `layers` (2026-11-22), in dp.',
  '     *',
  `     * Light: «${T.layers.light}».`,
  '     *',
  `     * Medium: «${T.layers.medium}».`,
  '     */',
  '    internal object Layers {',
  '        /** `overlay.inset`: an overlay stands this far inside the window\'s edge. */',
  d('OVERLAY_INSET', T.layers['overlay.inset']),
  '',
  '        /** `sheet.overhang`: a sheet\'s edge and corners go this far past the screen\'s edge. */',
  d('SHEET_OVERHANG', T.layers['sheet.overhang']),
  '',
  '        /** `sheet.scrimStrip`: the scrim left above a full bottom sheet, at least. */',
  d('SHEET_SCRIM_STRIP', T.layers['sheet.scrimStrip']),
  '    }',
  '',
  '    internal object Medium {',
  d('SPEED', T.medium['medium.speed']), d('WAVELENGTH', T.medium['medium.wavelength']), d('REACH', T.medium['medium.reach']),
  d('DAMPING_MS', T.medium['medium.damping']), d('CELL', T.medium['medium.cell']), d('CONTOUR', T.medium['medium.contour']),
  '',
  '        /** Named by the tokens, held by no constant of the engine (research §1.4 X4). */',
  d('CONTOUR_NEIGHBOR', T.medium['medium.contour.neighbor']),
  d('BRIGHTNESS', T.medium['medium.brightness']),
  '',
  '        /** Named by the tokens, held by no constant of the engine (research §1.4 X4). */',
  d('NEIGHBOR', T.medium['medium.neighbor']),
  d('TAP_DECAY_MS', ev['medium.tap'].decay), d('RELEASE_DECAY_MS', ev['medium.release'].decay),
  d('WAKE_AMPLITUDE', ev['medium.wake'].amplitude), d('WAKE_EVERY', ev['medium.wake'].everyDp), d('WAKE_REACH', ev['medium.wake'].reach),
  d('PULSE_PERIOD_MS', ev['medium.pulse'].period), d('PULSE_AMPLITUDE', ev['medium.pulse'].amplitude), d('PULSE_WAVELENGTH', ev['medium.pulse'].wavelength),
  i('JOLT_COUNT', ev['medium.jolt'].count), d('JOLT_GAP_MS', ev['medium.jolt'].gap), d('JOLT_WAVELENGTH', ev['medium.jolt'].wavelength),
  d('JOLT_REACH', ev['medium.jolt'].reach),
  d('SWELL_DURATION_MS', ev['medium.swell'].duration), d('SWELL_AMPLITUDE', ev['medium.swell'].amplitude),
  d('SWELL_WAVELENGTH', ev['medium.swell'].wavelength), d('SWELL_SPEED', ev['medium.swell'].speed), d('SWELL_REACH', ev['medium.swell'].reach),
  '    }',
  '',
  '    internal object Type {',
  `        val Display: FieldTypeRole = ${role('type.display')}`,
  `        val Headline: FieldTypeRole = ${role('type.headline')}`,
  `        val Title: FieldTypeRole = ${role('type.title')}`,
  `        val Body: FieldTypeRole = ${role('type.body')}`,
  `        val Label: FieldTypeRole = ${role('type.label')}`,
  `        val Tab: FieldTypeRole = ${role('type.tab')}`,
  `        val Section: FieldTypeRole = ${role('type.section')}`,
  '    }',
  '',
  '    internal object ReducedMotion {',
  `        /** \`reducedMotion.morph\`: «${T.reducedMotion.morph}». */`,
  d('MORPH_CROSSFADE_MS', Number(T.reducedMotion.morph.match(/(\d+) ms/)[1])),
  '    }',
  '',
  '    internal object Icons {',
  d('GRID', T.icons.grid), d('LIVE_AREA', T.icons.liveArea), d('STROKE', T.icons.stroke), d('MIN_GAP', T.icons.minGap),
  d('DOT', T.icons.dot), d('CORNER_RADIUS', T.icons.cornerRadius),
  '    }',
  '}',
  '',
].join('\n');

if (problems.length) {
  console.error('tokens.json and the engine disagree:\n  ' + problems.join('\n  '));
  process.exit(1);
}
const have = fs.existsSync(out) ? fs.readFileSync(out, 'utf8') : null;
if (check) {
  if (have !== kt) {
    console.error(`stale: ${path.relative(root, out)}; run node scripts/tokens.mjs`);
    process.exit(1);
  }
  console.log(`tokens: FieldTokens.kt matches tokens.json; ${pairs.length} values agree with the engine, ${Object.keys(KNOWN).length} known disagreement`);
} else {
  fs.mkdirSync(path.dirname(out), { recursive: true });
  fs.writeFileSync(out, kt);
  console.log(`wrote ${path.relative(root, out)}; ${pairs.length} values agree with the engine, ${Object.keys(KNOWN).length} known disagreement`);
}
