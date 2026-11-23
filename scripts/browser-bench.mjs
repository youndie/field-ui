#!/usr/bin/env node
// B-57 in a browser: the wasm sample in Chrome at a phone's viewport, its frames timed and its finger moved through
// the DevTools protocol (Node 24 has WebSocket, so no dependency).
//
//   node scripts/browser-bench.mjs run <out dir> [--rates 1,4,6] [--rounds 3] [--seconds 10] [--scenes a,b,…] [--headed]
//   node scripts/browser-bench.mjs shots <out dir> [--headed]
//   … --android: in Chrome on the phone `adb` sees (ANDROID_SERIAL picks one), its own screen and touch, no throttling
//
// `run` serves `sample/build/dist/wasmJs/productionExecutable` (build it first with
// `./gradlew :sample:wasmJsBrowserDistribution`), opens `?bench=<scenes>` once per CPU throttling rate
// (`Emulation.setCPUThrottlingRate`, DevTools' "4× / 6× slowdown"), and writes `frames-<rate>x.csv` and `report.md`.
// A frame's work is the time spent in the page's animation-frame callbacks for one vsync — where Compose recomposes,
// lays out, draws and hands Skia's commands to WebGL — summed per timestamp; the GPU's share runs in another process
// and is not in it. `shots` photographs every section of the kit in both themes at the same viewport.
import { spawn } from 'node:child_process';
import { existsSync, mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { createServer } from 'node:http';
import { tmpdir } from 'node:os';
import { extname, join, resolve } from 'node:path';
import { setTimeout as sleep } from 'node:timers/promises';

const ROOT = resolve(new URL('..', import.meta.url).pathname);
const DIST = join(ROOT, 'sample/build/dist/wasmJs/productionExecutable');
const CHROME = process.env.CHROME_BIN ?? '/Applications/Google Chrome.app/Contents/MacOS/Google Chrome';
// The Pixel 6a's browser: 412 × 915 CSS px at a device pixel ratio of 2.625.
const VIEW = { width: 412, height: 915, deviceScaleFactor: 2.625, mobile: true };
const ALL = ['Blank', 'Breathe', 'Tap', 'Wake', 'Control', 'KitIdle', 'KitScroll'];
const SECTIONS = ['Actions', 'Communication', 'Containment', 'Navigation', 'Selection', 'TextInputs', 'Screens'];
const VSYNC_MS = 1000 / 60;

const [mode, outArg, ...rest] = process.argv.slice(2);
const opt = (name, dflt) => (rest.includes(`--${name}`) ? rest[rest.indexOf(`--${name}`) + 1] : dflt);
const headed = rest.includes('--headed');
// The phone's own Chrome over `adb`: the page reaches this machine's server through `adb reverse`, DevTools reaches the
// browser through `adb forward`. Nothing is emulated there: the phone's viewport, pixel ratio, touch and CPU.
const android = rest.includes('--android');
const ADB = process.env.ADB ?? `${process.env.HOME}/Library/Android/sdk/platform-tools/adb`;
const PHONE_PORT = 8765;
const DEVTOOLS_PORT = 9333;
if (rest.includes('--dpr')) VIEW.deviceScaleFactor = Number(opt('dpr'));
if (!['run', 'shots'].includes(mode) || !outArg) {
  console.error('usage: browser-bench.mjs run|shots <out dir> [options]');
  process.exit(2);
}
if (!existsSync(join(DIST, 'index.html'))) {
  console.error(`no ${DIST}/index.html: run ./gradlew :sample:wasmJsBrowserDistribution first`);
  process.exit(2);
}
const out = resolve(outArg);
mkdirSync(out, { recursive: true });

class Cdp {
  constructor(ws) {
    this.ws = ws; this.id = 0; this.pending = new Map(); this.listeners = [];
    ws.addEventListener('message', (e) => {
      const msg = JSON.parse(e.data);
      if (msg.id && this.pending.has(msg.id)) {
        const { ok, fail } = this.pending.get(msg.id); this.pending.delete(msg.id);
        msg.error ? fail(new Error(`${msg.error.message} ${msg.error.data ?? ''}`)) : ok(msg.result);
      } else for (const l of [...this.listeners]) l(msg);
    });
  }
  send(method, params = {}, sessionId) {
    const id = ++this.id;
    this.ws.send(JSON.stringify({ id, method, params, sessionId }));
    return new Promise((ok, fail) => this.pending.set(id, { ok, fail }));
  }
}

function serve() {
  const types = { '.html': 'text/html', '.js': 'text/javascript', '.mjs': 'text/javascript', '.wasm': 'application/wasm',
    '.css': 'text/css', '.json': 'application/json', '.ttf': 'font/ttf', '.png': 'image/png', '.svg': 'image/svg+xml' };
  const server = createServer((req, res) => {
    const u = new URL(req.url, 'http://x');
    const path = decodeURIComponent(u.pathname);
    // The control's sleep: the page blocks on a synchronous request for this long, its thread idle.
    // The phone's blank: opened by an intent so its tab is the one in front, then navigated to the bench.
    if (path === '/__blank') { res.writeHead(200, { 'Content-Type': 'text/html' }); res.end('<!doctype html><title>bench</title>'); return; }
    if (path === '/__sleep') { setTimeout(() => { res.writeHead(204); res.end(); }, Number(u.searchParams.get('ms'))); return; }
    const file = join(DIST, path === '/' ? 'index.html' : path);
    if (!file.startsWith(DIST) || !existsSync(file)) { res.writeHead(404); res.end(); return; }
    res.writeHead(200, { 'Content-Type': types[extname(file)] ?? 'application/octet-stream', 'Cache-Control': 'no-store',
      // Cross-origin isolation: without it `performance.now()` is coarsened to 100 µs.
      'Cross-Origin-Opener-Policy': 'same-origin', 'Cross-Origin-Embedder-Policy': 'require-corp' });
    res.end(readFileSync(file));
  });
  return new Promise((ok) => server.listen(android ? PHONE_PORT : 0, '127.0.0.1', () => ok(server)));
}

function adb(...args) {
  return new Promise((ok, fail) => {
    const p = spawn(ADB, args, { stdio: ['ignore', 'pipe', 'inherit'] });
    let out = '';
    p.stdout.on('data', (d) => (out += d));
    p.on('exit', (code) => (code === 0 ? ok(out) : fail(new Error(`adb ${args.join(' ')}: ${code}`))));
  });
}

/** Chrome on the phone, brought to the front, its DevTools forwarded; the page reaches the server by `adb reverse`. */
async function phone() {
  await adb('reverse', `tcp:${PHONE_PORT}`, `tcp:${PHONE_PORT}`);
  await adb('forward', `tcp:${DEVTOOLS_PORT}`, 'localabstract:chrome_devtools_remote');
  await sleep(1500);
  const info = await fetch(`http://127.0.0.1:${DEVTOOLS_PORT}/json/version`).then((r) => r.json());
  const ws = new WebSocket(info.webSocketDebuggerUrl);
  await new Promise((ok, fail) => { ws.onopen = ok; ws.onerror = fail; });
  const model = (await adb('shell', 'getprop', 'ro.product.model')).trim();
  return { cdp: new Cdp(ws), version: `${info.Browser} on ${model}`, close: () => ws.close() };
}

async function launch() {
  if (android) return phone();
  const profile = mkdtempSync(join(tmpdir(), 'field-bench-'));
  const args = [`--remote-debugging-port=0`, `--user-data-dir=${profile}`, '--no-first-run', '--no-default-browser-check',
    // Nothing in the page may be slowed for being in the background: the window is never in front in headless mode.
    '--disable-background-timer-throttling', '--disable-renderer-backgrounding', '--disable-backgrounding-occluded-windows',
    '--enable-gpu', '--use-angle=metal', 'about:blank'];
  if (!headed) args.unshift('--headless=new');
  const proc = spawn(CHROME, args, { stdio: 'ignore' });
  const portFile = join(profile, 'DevToolsActivePort');
  for (let i = 0; i < 100 && !existsSync(portFile); i++) await sleep(100);
  const [port, path] = readFileSync(portFile, 'utf8').trim().split('\n');
  const ws = new WebSocket(`ws://127.0.0.1:${port}${path}`);
  await new Promise((ok, fail) => { ws.onopen = ok; ws.onerror = fail; });
  const version = (await fetch(`http://127.0.0.1:${port}/json/version`).then((r) => r.json())).Browser;
  // Whatever ends this process takes Chrome and its profile with it (B-89: leaked headless Chromes filled the disk).
  const reap = () => {
    try { proc.kill('SIGKILL'); } catch {}
    try { rmSync(profile, { recursive: true, force: true }); } catch {}
  };
  process.once('exit', reap);
  for (const [signal, code] of [['SIGINT', 130], ['SIGTERM', 143], ['SIGHUP', 129]]) {
    process.once(signal, () => { reap(); process.exit(code); });
  }
  return { cdp: new Cdp(ws), version, close: () => { ws.close(); reap(); process.removeListener('exit', reap); } };
}

// Times every animation-frame callback while a bench window is open, and every input handler between frames (a touch,
// a pointer, a mouse or a wheel event, where Compose hit-tests and scrolls): [scene, round, vsync timestamp, frame ms,
// input ms since the previous frame].
const TIMER = `(() => {
  const raf = window.requestAnimationFrame.bind(window);
  const rec = []; globalThis.benchFrames = rec;
  let input = 0;
  const timed = /^(touch|pointer|mouse|wheel)/;
  const add = EventTarget.prototype.addEventListener;
  const wrapped = new WeakMap();
  EventTarget.prototype.addEventListener = function (type, listener, options) {
    if (!timed.test(type) || typeof listener !== 'function') return add.call(this, type, listener, options);
    let w = wrapped.get(listener);
    if (!w) {
      w = function (e) { const t0 = performance.now(); try { return listener.call(this, e); } finally { input += performance.now() - t0; } };
      wrapped.set(listener, w);
    }
    return add.call(this, type, w, options);
  };
  const remove = EventTarget.prototype.removeEventListener;
  EventTarget.prototype.removeEventListener = function (type, listener, options) {
    return remove.call(this, type, (listener && wrapped.get(listener)) || listener, options);
  };
  window.requestAnimationFrame = (cb) => raf((ts) => {
    const t0 = performance.now();
    try { cb(ts); } finally {
      if (globalThis.benchScene) { rec.push([globalThis.benchScene, globalThis.benchRound, ts, performance.now() - t0, input]); }
      input = 0;
    }
  });
})();`;

/**
 * A tab to drive. On the phone a tab DevTools creates stays behind the one shown and gets no animation frames, so the
 * blank is opened by an intent, in front, and found by its address.
 */
async function newTab(cdp) {
  if (!android) return (await cdp.send('Target.createTarget', { url: 'about:blank' })).targetId;
  const blank = `http://localhost:${PHONE_PORT}/__blank?${Date.now()}`;
  await adb('shell', 'am', 'start', '-a', 'android.intent.action.VIEW', '-d', `'${blank}'`, 'com.android.chrome');
  for (let i = 0; i < 50; i++) {
    const { targetInfos } = await cdp.send('Target.getTargets');
    const t = targetInfos.find((x) => x.type === 'page' && x.url === blank);
    if (t) return t.targetId;
    await sleep(200);
  }
  throw new Error(`the phone never opened ${blank}`);
}

async function page(cdp, url, { rate = 1 } = {}) {
  const targetId = await newTab(cdp);
  const { sessionId } = await cdp.send('Target.attachToTarget', { targetId, flatten: true });
  const errors = [];
  let touching = false;
  // Window pixels to CSS pixels: the emulated ratio, or the phone's own once its page has loaded.
  let ratio = VIEW.deviceScaleFactor;
  const listener = (msg) => {
    if (msg.sessionId !== sessionId) return;
    if (msg.method === 'Runtime.exceptionThrown') errors.push(msg.params.exceptionDetails.exception?.description ?? msg.params.exceptionDetails.text);
    if (msg.method === 'Runtime.consoleAPICalled' && msg.params.type === 'error') errors.push(msg.params.args.map((a) => a.value ?? a.description).join(' '));
    if (msg.method === 'Runtime.bindingCalled' && msg.params.name === 'benchInput') {
      const [kind, xs, ys] = msg.params.payload.split(' ');
      const p = { x: Number(xs) / ratio, y: Number(ys) / ratio, id: 1, radiusX: 4, radiusY: 4, force: 1 };
      if (kind === 'start') { touching = true; cdp.send('Input.dispatchTouchEvent', { type: 'touchStart', touchPoints: [p] }, sessionId); }
      if (kind === 'move' && touching) cdp.send('Input.dispatchTouchEvent', { type: 'touchMove', touchPoints: [p] }, sessionId);
      if (kind === 'end' && touching) { touching = false; cdp.send('Input.dispatchTouchEvent', { type: 'touchEnd', touchPoints: [] }, sessionId); }
    }
  };
  cdp.listeners.push(listener);
  await cdp.send('Page.enable', {}, sessionId);
  await cdp.send('Runtime.enable', {}, sessionId);
  await cdp.send('Runtime.addBinding', { name: 'benchInput' }, sessionId);
  await cdp.send('Page.addScriptToEvaluateOnNewDocument', { source: TIMER }, sessionId);
  if (!android) {
    await cdp.send('Emulation.setDeviceMetricsOverride', VIEW, sessionId);
    await cdp.send('Emulation.setTouchEmulationEnabled', { enabled: true, maxTouchPoints: 5 }, sessionId);
    await cdp.send('Emulation.setCPUThrottlingRate', { rate }, sessionId);
  }
  const evaluate = async (expression) => {
    const r = await cdp.send('Runtime.evaluate', { expression, awaitPromise: true, returnByValue: true }, sessionId);
    if (r.exceptionDetails) throw new Error(r.exceptionDetails.exception?.description ?? r.exceptionDetails.text);
    return r.result.value;
  };
  if (android) {
    ratio = (await cdp.send('Runtime.evaluate', { expression: 'devicePixelRatio', returnByValue: true }, sessionId)).result.value;
  }
  await cdp.send('Page.navigate', { url }, sessionId);
  return {
    evaluate, errors,
    shot: async () => Buffer.from((await cdp.send('Page.captureScreenshot', { format: 'png' }, sessionId)).data, 'base64'),
    close: async () => { cdp.listeners.splice(cdp.listeners.indexOf(listener), 1); await cdp.send('Target.closeTarget', { targetId }); },
  };
}

const RENDERER = `(() => { const g = document.createElement('canvas').getContext('webgl2');
  const e = g && g.getExtension('WEBGL_debug_renderer_info'); return g ? g.getParameter(e ? e.UNMASKED_RENDERER_WEBGL : g.RENDERER) : 'no webgl2'; })()`;

const quantile = (xs, q) => {
  if (!xs.length) return NaN;
  const s = [...xs].sort((a, b) => a - b);
  const i = (s.length - 1) * q, lo = Math.floor(i), hi = Math.ceil(i);
  return s[lo] + (s[hi] - s[lo]) * (i - lo);
};
const f2 = (x) => (Number.isFinite(x) ? x.toFixed(2) : '—');

/** Per scene: frames a second, the frame's work at p50 and p95, and vsyncs missed between consecutive frames. */
function summarise(rows, rounds, seconds) {
  const frames = new Map(); // `${scene}|${round}|${ts}` → ms, the frame's callbacks and the input handled before it
  const inputs = new Map();
  for (const [scene, round, ts, ms, input = 0] of rows) {
    const k = `${scene}|${round}|${ts}`;
    frames.set(k, (frames.get(k) ?? 0) + ms + input);
    inputs.set(k, (inputs.get(k) ?? 0) + input);
  }
  const by = new Map();
  for (const [k, ms] of frames) {
    const [scene, round, ts] = k.split('|');
    if (!by.has(scene)) by.set(scene, { work: [], input: [], rounds: new Map() });
    const s = by.get(scene);
    s.work.push(ms);
    s.input.push(inputs.get(k));
    if (!s.rounds.has(round)) s.rounds.set(round, []);
    s.rounds.get(round).push(Number(ts));
  }
  const table = {};
  for (const [scene, s] of by) {
    let gaps = 0, missed = 0;
    for (const ts of s.rounds.values()) {
      ts.sort((a, b) => a - b);
      for (let i = 1; i < ts.length; i++) {
        gaps++;
        const d = ts[i] - ts[i - 1];
        if (d > 1.5 * VSYNC_MS) missed += Math.round(d / VSYNC_MS) - 1;
      }
    }
    table[scene] = { fps: s.work.length / (rounds * seconds), p50: quantile(s.work, 0.5), p95: quantile(s.work, 0.95),
      input95: quantile(s.input, 0.95),
      missedShare: gaps ? missed / (gaps + missed) : NaN };
  }
  return table;
}

async function run() {
  const rates = android ? [1] : opt('rates', '1,4,6').split(',').map(Number);
  const rounds = Number(opt('rounds', 3)), seconds = Number(opt('seconds', 10));
  const scenes = opt('scenes', ALL.join(','));
  const extra = opt('query', '');
  const server = await serve();
  const base = `http://127.0.0.1:${server.address().port}/`;
  const chrome = await launch();
  const lines = [];
  try {
    for (const rate of rates) {
      const url = `${base}?bench=${scenes}&rounds=${rounds}&seconds=${seconds}${extra ? '&' + extra : ''}`;
      const p = await page(chrome.cdp, url, { rate });
      const budget = (scenes.split(',').length * rounds * (seconds + 1.5) + 60) * 1000;
      const t0 = Date.now();
      while (!(await p.evaluate('globalThis.benchDone === true'))) {
        if (Date.now() - t0 > budget) throw new Error(`rate ${rate}: no benchDone within ${budget / 1000} s; errors: ${p.errors.join(' | ')}`);
        await sleep(2000);
      }
      const rows = await p.evaluate('globalThis.benchFrames');
      const waits = (await p.evaluate('globalThis.benchWaits ?? []'));
      const wait = waits.length ? quantile(waits, 0.5) : NaN;
      const renderer = await p.evaluate(RENDERER);
      writeFileSync(join(out, `frames-${rate}x.csv`),
        `# ${chrome.version}, ${android ? 'phone' : headed ? 'headed' : 'headless'}, ${renderer}, ${android ? 'the phone\'s viewport' : `viewport ${VIEW.width}x${VIEW.height}@${VIEW.deviceScaleFactor}`}, ` +
        `cpu throttling ${rate}x, ${rounds} rounds x ${seconds} s\nscene,round,vsync_ms,work_ms,input_ms\n` +
        rows.map((r) => r.join(',')).join('\n') + '\n');
      const t = summarise(rows, rounds, seconds);
      lines.push(android ? '## The phone\'s Chrome\n' : `## ${rate}× CPU throttling\n`, `${chrome.version}, ${android ? 'phone' : headed ? 'headed' : 'headless'}, WebGL: ${renderer}; errors: ${p.errors.length ? p.errors.join(' | ') : 'none'}\n`,
        '| Scene | frames/s | work p50 | work p95 | of it input p95 | missed vsyncs |', '|---|---|---|---|---|---|');
      for (const s of scenes.split(',')) {
        const r = t[s];
        const animating = ['Tap', 'Wake', 'Control', 'KitScroll', 'Tick', 'PlainScroll'].includes(s);
        lines.push(r ? `| ${s} | ${r.fps.toFixed(1)} | ${f2(r.p50)} | ${f2(r.p95)} | ${f2(r.input95)} | ${animating && Number.isFinite(r.missedShare) ? (100 * r.missedShare).toFixed(1) + ' %' : '—'} |` : `| ${s} | 0 | — | — | — | — |`);
      }
      if (t.Control && t.Tap) lines.push('', `Control − Tap at p50: **${f2(t.Control.p50 - t.Tap.p50)} ms** for a wait of ${f2(wait)} ms (p50 of ${waits.length}).`);
      if (t.Control && t.Tick) lines.push('', `Control − Tick at p50: **${f2(t.Control.p50 - t.Tick.p50)} ms** for a wait of ${f2(wait)} ms (p50 of ${waits.length}).`);
      lines.push('');
      console.log(lines.slice(-scenes.split(',').length - 6).join('\n'));
      await p.close();
    }
  } finally {
    chrome.close();
    server.close();
  }
  writeFileSync(join(out, 'report.md'), `# Browser frame cost (B-57)\n\n${lines.join('\n')}\n`);
}

async function shots() {
  const server = await serve();
  const base = `http://127.0.0.1:${server.address().port}/`;
  const chrome = await launch();
  const errors = [];
  try {
    for (const theme of ['dark', 'light']) {
      for (const section of SECTIONS) {
        const p = await page(chrome.cdp, `${base}?section=${section}&theme=${theme}`);
        await sleep(3000);
        writeFileSync(join(out, `${section}-${theme}.png`), await p.shot());
        if (p.errors.length) errors.push(`${section}-${theme}: ${p.errors.join(' | ')}`);
        await p.close();
      }
    }
  } finally {
    chrome.close();
    server.close();
  }
  console.log(errors.length ? errors.join('\n') : 'no page errors');
}

await (mode === 'run' ? run() : shots());
